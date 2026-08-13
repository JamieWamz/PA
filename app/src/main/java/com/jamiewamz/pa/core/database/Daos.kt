package com.jamiewamz.pa.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: AggregatedNotificationEntity): Long

    @Query("SELECT * FROM notifications ORDER BY postedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 2_000): Flow<List<AggregatedNotificationEntity>>

    @Query("SELECT * FROM notifications WHERE postedAt >= :since ORDER BY postedAt DESC LIMIT :limit")
    suspend fun since(since: Long, limit: Int = 100): List<AggregatedNotificationEntity>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("UPDATE notifications SET isRead = 1 WHERE stableKey = :key")
    suspend fun markRead(key: String)

    @Query("DELETE FROM notifications WHERE capturedAt < :before")
    suspend fun deleteOlderThan(before: Long): Int
}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: TransactionEntity): Long

    @Upsert
    suspend fun upsert(item: TransactionEntity)

    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE occurredAt >= :since ORDER BY occurredAt DESC")
    suspend fun since(since: Long): List<TransactionEntity>

    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN direction = 'INCOME' THEN amountMinor ELSE 0 END), 0)
        FROM transactions WHERE occurredAt >= :since AND currency = :currency
        """,
    )
    fun observeIncomeSince(since: Long, currency: String): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN direction = 'EXPENSE' THEN amountMinor ELSE 0 END), 0)
        FROM transactions WHERE occurredAt >= :since AND currency = :currency
        """,
    )
    fun observeExpensesSince(since: Long, currency: String): Flow<Long>

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE transactions SET counterparty = :counterparty WHERE id = :id")
    suspend fun updateCounterparty(id: String, counterparty: String)
}

@Dao
interface FocusSessionDao {
    @Upsert
    suspend fun upsert(item: FocusSessionEntity)

    @Query("SELECT * FROM focus_sessions WHERE endsAt >= :now ORDER BY startsAt ASC")
    fun observeUpcoming(now: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE startsAt >= :since ORDER BY startsAt DESC")
    suspend fun since(since: Long): List<FocusSessionEntity>
}

@Dao
interface AiInsightDao {
    @Upsert
    suspend fun upsert(item: AiInsightEntity)

    @Query("SELECT * FROM ai_insights WHERE isDismissed = 0 ORDER BY createdAt DESC LIMIT :limit")
    fun observeActive(limit: Int = 50): Flow<List<AiInsightEntity>>

    @Query("UPDATE ai_insights SET isDismissed = 1 WHERE id = :id")
    suspend fun dismiss(id: String)

    @Query("DELETE FROM ai_insights WHERE createdAt < :before")
    suspend fun deleteOlderThan(before: Long): Int
}
