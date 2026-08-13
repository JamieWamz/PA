package com.jamiewamz.pa.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jamiewamz.pa.core.security.AppLockController
import com.jamiewamz.pa.ui.screens.DashboardScreen
import com.jamiewamz.pa.ui.screens.InboxScreen
import com.jamiewamz.pa.ui.screens.InsightsScreen
import com.jamiewamz.pa.ui.screens.LedgerScreen
import com.jamiewamz.pa.ui.screens.SettingsScreen
import com.jamiewamz.pa.ui.theme.PaTheme

private enum class Destination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    INBOX("Inbox", Icons.Outlined.Inbox),
    LEDGER("Ledger", Icons.Outlined.AccountBalanceWallet),
    AI("AI", Icons.Outlined.AutoAwesome),
    SETTINGS("Settings", Icons.Outlined.Settings),
}

@Composable
fun PaApp(
    viewModel: MainViewModel,
    lockController: AppLockController,
    requestUnlock: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val locked by lockController.isLocked.collectAsStateWithLifecycle()

    PaTheme(settings.themeMode) {
        if (locked && settings.biometricEnabled) {
            LockedScreen(requestUnlock)
        } else {
            MainContent(viewModel)
        }
    }
}

@Composable
private fun LockedScreen(requestUnlock: () -> Unit) {
    LaunchedEffect(Unit) { requestUnlock() }
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text("PA is locked", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Use biometrics or your secure screen lock. Configure a device credential in Android Settings if unlock is unavailable.",
            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = requestUnlock) { Text("Unlock") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainContent(viewModel: MainViewModel) {
    var destination by rememberSaveable { mutableStateOf(Destination.HOME) }
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val insights by viewModel.insights.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val summary by viewModel.financeSummary.collectAsStateWithLifecycle()
    val unread by viewModel.unreadCount.collectAsStateWithLifecycle()
    val rootStatus by viewModel.rootStatus.collectAsStateWithLifecycle()
    val aiStatus by viewModel.aiStatus.collectAsStateWithLifecycle()
    val smsImportStatus by viewModel.smsImportStatus.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (destination) {
                            Destination.HOME -> "PA"
                            Destination.INBOX -> "Unified inbox"
                            Destination.LEDGER -> "Financial ledger"
                            Destination.AI -> "AI insights"
                            Destination.SETTINGS -> "Settings"
                        },
                    )
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { item ->
                    NavigationBarItem(
                        selected = destination == item,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            destination = item
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = {
                            Text(
                                if (item == Destination.INBOX && unread > 0) {
                                    "Inbox ${unread.coerceAtMost(99)}"
                                } else item.label,
                            )
                        },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        AnimatedContent(
            targetState = destination,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "primary-navigation",
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) { screen ->
            when (screen) {
                Destination.HOME -> DashboardScreen(
                    finance = summary,
                    notifications = notifications,
                    insights = insights,
                    focusSessions = focusSessions,
                    onStartFocus = viewModel::startFocus,
                )
                Destination.INBOX -> InboxScreen(
                    notifications = notifications,
                    smsImportStatus = smsImportStatus,
                    onImportSms = viewModel::importSmsHistory,
                    onSmsPermissionDenied = viewModel::onSmsPermissionDenied,
                    onMarkRead = viewModel::markNotificationRead,
                )
                Destination.LEDGER -> LedgerScreen(
                    transactions = transactions,
                    summary = summary,
                    onAdd = viewModel::addManualTransaction,
                    onDelete = viewModel::deleteTransaction,
                    onExport = viewModel::exportLedger,
                )
                Destination.AI -> InsightsScreen(
                    insights = insights,
                    status = aiStatus,
                    modelBundled = viewModel.isModelBundled,
                    onGenerate = viewModel::generateBriefing,
                    onDismiss = viewModel::dismissInsight,
                )
                Destination.SETTINGS -> SettingsScreen(
                    appSettings = settings,
                    rootStatus = rootStatus,
                    onBiometricChanged = viewModel::setBiometric,
                    onLockTimeoutChanged = viewModel::setLockTimeout,
                    onThemeChanged = viewModel::setTheme,
                    onDailyBriefingChanged = viewModel::setDailyBriefing,
                    onContactsGranted = viewModel::enrichTransactionContacts,
                    onCheckRoot = viewModel::checkRoot,
                )
            }
        }
    }
}
