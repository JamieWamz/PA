package com.jamiewamz.pa

import android.content.Context
import com.jamiewamz.pa.core.database.DatabaseFactory
import com.jamiewamz.pa.core.security.AppLockController
import com.jamiewamz.pa.core.settings.SettingsRepository
import com.jamiewamz.pa.data.repository.FocusRepository
import com.jamiewamz.pa.data.repository.InsightRepository
import com.jamiewamz.pa.data.repository.LedgerRepository
import com.jamiewamz.pa.data.repository.NotificationRepository
import com.jamiewamz.pa.feature.root.RootAutomationManager
import com.jamiewamz.pa.feature.root.RootShell
import com.jamiewamz.pa.feature.ai.AiContextSynthesizer
import com.jamiewamz.pa.feature.ai.AiManager
import com.jamiewamz.pa.feature.ai.LiteRtLmLocalAiEngine
import com.jamiewamz.pa.feature.ai.UsageSummaryProvider
import com.jamiewamz.pa.feature.focus.FocusAutomationManager
import com.jamiewamz.pa.feature.finance.ContactNameResolver
import com.jamiewamz.pa.feature.finance.TransactionContactEnricher
import com.jamiewamz.pa.feature.finance.LedgerExporter
import com.jamiewamz.pa.feature.notifications.NotificationIngestor
import com.jamiewamz.pa.feature.notifications.SmsHistoryImporter

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DatabaseFactory.create(appContext)
    }

    val notificationRepository by lazy { NotificationRepository(database.notificationDao()) }
    val ledgerRepository by lazy { LedgerRepository(database.transactionDao()) }
    val contactNameResolver by lazy { ContactNameResolver(appContext) }
    val transactionContactEnricher by lazy {
        TransactionContactEnricher(ledgerRepository, contactNameResolver)
    }
    val ledgerExporter by lazy { LedgerExporter(appContext) }
    val notificationIngestor by lazy {
        NotificationIngestor(notificationRepository, ledgerRepository, contactNameResolver)
    }
    val smsHistoryImporter by lazy { SmsHistoryImporter(appContext, notificationIngestor) }
    val focusRepository by lazy { FocusRepository(database.focusSessionDao()) }
    val insightRepository by lazy { InsightRepository(database.aiInsightDao()) }
    val settingsRepository by lazy { SettingsRepository(appContext) }
    val appLockController by lazy { AppLockController() }
    val rootAutomationManager by lazy {
        RootAutomationManager(appContext.packageName, RootShell())
    }
    val localAiEngine by lazy { LiteRtLmLocalAiEngine(appContext) }
    val aiManager by lazy {
        AiManager(
            notifications = notificationRepository,
            ledger = ledgerRepository,
            focus = focusRepository,
            insights = insightRepository,
            usage = UsageSummaryProvider(appContext),
            synthesizer = AiContextSynthesizer(),
            engine = localAiEngine,
        )
    }
    val focusAutomationManager by lazy {
        FocusAutomationManager(appContext, focusRepository, rootAutomationManager)
    }
}
