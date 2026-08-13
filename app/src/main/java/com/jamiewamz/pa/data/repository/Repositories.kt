package com.jamiewamz.pa.data.repository

import com.jamiewamz.pa.core.database.AggregatedNotificationEntity
import com.jamiewamz.pa.core.database.AiInsightDao
import com.jamiewamz.pa.core.database.AiInsightEntity
import com.jamiewamz.pa.core.database.FocusSessionDao
import com.jamiewamz.pa.core.database.FocusSessionEntity
import com.jamiewamz.pa.core.database.NotificationDao
import com.jamiewamz.pa.core.database.TransactionDao
import com.jamiewamz.pa.core.database.TransactionEntity
import kotlinx.coroutines.flow.Flow

class NotificationRepository(private val dao: NotificationDao) {
    fun observeRecent(): Flow<List<AggregatedNotificationEntity>> = dao.observeRecent()
    fun observeUnreadCount(): Flow<Int> = dao.observeUnreadCount()
    suspend fun store(item: AggregatedNotificationEntity): Boolean = dao.insert(item) != -1L
    suspend fun markRead(key: String) = dao.markRead(key)
    suspend fun since(timestamp: Long) = dao.since(timestamp)
}

class LedgerRepository(private val dao: TransactionDao) {
    fun observeAll(): Flow<List<TransactionEntity>> = dao.observeAll()
    fun observeIncomeSince(timestamp: Long, currency: String = "ZMW") =
        dao.observeIncomeSince(timestamp, currency)
    fun observeExpensesSince(timestamp: Long, currency: String = "ZMW") =
        dao.observeExpensesSince(timestamp, currency)
    suspend fun add(item: TransactionEntity) = dao.upsert(item)
    suspend fun addIfAbsent(item: TransactionEntity): Boolean = dao.insert(item) != -1L
    suspend fun delete(id: String) = dao.delete(id)
    suspend fun updateCounterparty(id: String, counterparty: String) =
        dao.updateCounterparty(id, counterparty)
    suspend fun since(timestamp: Long) = dao.since(timestamp)
}

class FocusRepository(private val dao: FocusSessionDao) {
    fun observeUpcoming(now: Long): Flow<List<FocusSessionEntity>> = dao.observeUpcoming(now)
    suspend fun save(item: FocusSessionEntity) = dao.upsert(item)
    suspend fun since(timestamp: Long) = dao.since(timestamp)
}

class InsightRepository(private val dao: AiInsightDao) {
    fun observeActive(): Flow<List<AiInsightEntity>> = dao.observeActive()
    suspend fun save(item: AiInsightEntity) = dao.upsert(item)
    suspend fun dismiss(id: String) = dao.dismiss(id)
}
