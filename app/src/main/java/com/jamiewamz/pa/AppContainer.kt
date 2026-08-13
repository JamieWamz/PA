package com.jamiewamz.pa

import android.content.Context
import com.jamiewamz.pa.core.database.DatabaseFactory
import com.jamiewamz.pa.data.repository.FocusRepository
import com.jamiewamz.pa.data.repository.InsightRepository
import com.jamiewamz.pa.data.repository.LedgerRepository
import com.jamiewamz.pa.data.repository.NotificationRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DatabaseFactory.create(appContext)
    }

    val notificationRepository by lazy { NotificationRepository(database.notificationDao()) }
    val ledgerRepository by lazy { LedgerRepository(database.transactionDao()) }
    val focusRepository by lazy { FocusRepository(database.focusSessionDao()) }
    val insightRepository by lazy { InsightRepository(database.aiInsightDao()) }
}

