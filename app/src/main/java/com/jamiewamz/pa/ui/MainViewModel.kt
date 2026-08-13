package com.jamiewamz.pa.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jamiewamz.pa.AppContainer
import com.jamiewamz.pa.core.database.AggregatedNotificationEntity
import com.jamiewamz.pa.core.database.AiInsightEntity
import com.jamiewamz.pa.core.database.FocusSessionEntity
import com.jamiewamz.pa.core.database.TransactionDirection
import com.jamiewamz.pa.core.database.TransactionEntity
import com.jamiewamz.pa.core.settings.AppSettings
import com.jamiewamz.pa.core.settings.ThemeMode
import com.jamiewamz.pa.feature.ai.AiGenerationResult
import com.jamiewamz.pa.feature.notifications.SmsImportSummary
import com.jamiewamz.pa.feature.finance.LedgerExportFormat
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FinanceSummary(val incomeMinor: Long = 0, val expenseMinor: Long = 0)

enum class RootStatus { UNKNOWN, CHECKING, AVAILABLE, UNAVAILABLE }

sealed interface AiUiStatus {
    data object Idle : AiUiStatus
    data object Generating : AiUiStatus
    data object MissingModel : AiUiStatus
    data class Error(val message: String) : AiUiStatus
}

sealed interface SmsImportUiStatus {
    data object Idle : SmsImportUiStatus
    data object Importing : SmsImportUiStatus
    data class Complete(val summary: SmsImportSummary) : SmsImportUiStatus
    data object PermissionDenied : SmsImportUiStatus
    data class Error(val message: String) : SmsImportUiStatus
}

class MainViewModel(private val container: AppContainer) : ViewModel() {
    private val sharing = SharingStarted.WhileSubscribed(5_000)
    private val monthStart = LocalDate.now()
        .withDayOfMonth(1)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    val notifications: StateFlow<List<AggregatedNotificationEntity>> =
        container.notificationRepository.observeRecent()
            .stateIn(viewModelScope, sharing, emptyList())
    val unreadCount = container.notificationRepository.observeUnreadCount()
        .stateIn(viewModelScope, sharing, 0)
    val transactions: StateFlow<List<TransactionEntity>> = container.ledgerRepository.observeAll()
        .stateIn(viewModelScope, sharing, emptyList())
    val insights: StateFlow<List<AiInsightEntity>> = container.insightRepository.observeActive()
        .stateIn(viewModelScope, sharing, emptyList())
    val focusSessions: StateFlow<List<FocusSessionEntity>> =
        container.focusRepository.observeUpcoming(System.currentTimeMillis())
            .stateIn(viewModelScope, sharing, emptyList())
    val settings = container.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val financeSummary = combine(
        container.ledgerRepository.observeIncomeSince(monthStart),
        container.ledgerRepository.observeExpensesSince(monthStart),
        ::FinanceSummary,
    ).stateIn(viewModelScope, sharing, FinanceSummary())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _rootStatus = MutableStateFlow(RootStatus.UNKNOWN)
    val rootStatus = _rootStatus.asStateFlow()
    private val _aiStatus = MutableStateFlow<AiUiStatus>(AiUiStatus.Idle)
    val aiStatus = _aiStatus.asStateFlow()
    private val _smsImportStatus = MutableStateFlow<SmsImportUiStatus>(SmsImportUiStatus.Idle)
    val smsImportStatus = _smsImportStatus.asStateFlow()

    val isModelBundled: Boolean get() = container.localAiEngine.isModelBundled()

    fun markNotificationRead(key: String) = viewModelScope.launch {
        container.notificationRepository.markRead(key)
    }

    fun importSmsHistory() = viewModelScope.launch {
        if (_smsImportStatus.value == SmsImportUiStatus.Importing) return@launch
        _smsImportStatus.value = SmsImportUiStatus.Importing
        _smsImportStatus.value = runCatching { container.smsHistoryImporter.importLatest() }
            .fold(
                onSuccess = SmsImportUiStatus::Complete,
                onFailure = {
                    SmsImportUiStatus.Error(
                        if (it is SecurityException) {
                            "Android blocked SMS history access. Active and future notifications will still be indexed."
                        } else {
                            it.message ?: "Could not import SMS history"
                        },
                    )
                },
            )
    }

    fun onSmsPermissionDenied() {
        _smsImportStatus.value = SmsImportUiStatus.PermissionDenied
    }

    fun dismissInsight(id: String) = viewModelScope.launch {
        container.insightRepository.dismiss(id)
    }

    fun addManualTransaction(
        amount: String,
        currency: String,
        direction: TransactionDirection,
        counterparty: String,
        note: String,
    ) = viewModelScope.launch {
        runCatching {
            val decimal = amount.replace(",", "").toBigDecimal()
            require(decimal > BigDecimal.ZERO) { "Enter an amount greater than zero" }
            val normalizedCurrency = currency.trim().uppercase()
            require(Regex("^[A-Z]{3}$").matches(normalizedCurrency)) {
                "Use a three-letter currency code"
            }
            container.ledgerRepository.add(
                TransactionEntity(
                    id = UUID.randomUUID().toString(),
                    amountMinor = decimal.setScale(2, RoundingMode.HALF_UP)
                        .movePointRight(2)
                        .longValueExact(),
                    currency = normalizedCurrency,
                    direction = direction,
                    counterparty = counterparty.trim().ifBlank { "Manual entry" }.take(100),
                    note = note.trim().take(500),
                    occurredAt = System.currentTimeMillis(),
                    createdAt = System.currentTimeMillis(),
                    isReviewed = true,
                ),
            )
        }.onSuccess { _message.value = "Transaction saved" }
            .onFailure { _message.value = it.message ?: "Could not save transaction" }
    }

    fun deleteTransaction(id: String) = viewModelScope.launch {
        container.ledgerRepository.delete(id)
        _message.value = "Transaction deleted"
    }

    fun enrichTransactionContacts() = viewModelScope.launch {
        runCatching { container.transactionContactEnricher.enrich(transactions.value) }
            .onSuccess { count ->
                _message.value = if (count == 0) {
                    "No mobile-money contacts needed updating"
                } else {
                    "$count transaction ${if (count == 1) "name" else "names"} updated"
                }
            }
            .onFailure { _message.value = it.message ?: "Could not match transaction contacts" }
    }

    fun exportLedger(destination: Uri, format: LedgerExportFormat) = viewModelScope.launch {
        container.ledgerExporter.export(destination, format, transactions.value)
            .onSuccess { count ->
                _message.value = "$count transactions exported as ${format.name}"
            }
            .onFailure { _message.value = it.message ?: "Could not export the ledger" }
    }

    fun startFocus(title: String, minutes: Int, packageText: String) = viewModelScope.launch {
        val packages = packageText.split(',', '\n')
            .map(String::trim)
            .filter(String::isNotBlank)
            .toSet()
        container.focusAutomationManager.start(title, minutes, packages)
            .onSuccess { _message.value = "Focus mode active for $minutes minutes" }
            .onFailure { _message.value = it.message ?: "Could not start focus mode" }
    }

    fun checkRoot() = viewModelScope.launch {
        _rootStatus.value = RootStatus.CHECKING
        _rootStatus.value = if (container.rootAutomationManager.hasRootAccess()) {
            RootStatus.AVAILABLE
        } else {
            RootStatus.UNAVAILABLE
        }
    }

    fun generateBriefing() = viewModelScope.launch {
        if (_aiStatus.value == AiUiStatus.Generating) return@launch
        _aiStatus.value = AiUiStatus.Generating
        _aiStatus.value = when (val result = container.aiManager.generateDailyBriefing()) {
            is AiGenerationResult.Success -> AiUiStatus.Idle
            AiGenerationResult.ModelMissing -> AiUiStatus.MissingModel
            is AiGenerationResult.Failure -> AiUiStatus.Error(result.reason)
        }
    }

    fun setBiometric(enabled: Boolean) = viewModelScope.launch {
        container.settingsRepository.setBiometricEnabled(enabled)
        if (!enabled) container.appLockController.unlock()
    }

    fun setLockTimeout(timeoutMillis: Long) = viewModelScope.launch {
        container.settingsRepository.setLockTimeoutMillis(timeoutMillis)
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch {
        container.settingsRepository.setThemeMode(mode)
    }

    fun setDailyBriefing(enabled: Boolean, hour: Int) = viewModelScope.launch {
        runCatching { container.settingsRepository.setDailyBriefing(enabled, hour) }
            .onSuccess {
                _message.value = if (enabled) {
                    "Daily briefing scheduled"
                } else {
                    "Daily briefing disabled"
                }
            }
            .onFailure { _message.value = it.message ?: "Could not update briefing schedule" }
    }

    fun clearMessage() {
        _message.value = null
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(MainViewModel::class.java))
            return MainViewModel(container) as T
        }
    }
}
