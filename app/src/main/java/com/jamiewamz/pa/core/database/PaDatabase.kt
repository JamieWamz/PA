package com.jamiewamz.pa.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        AggregatedNotificationEntity::class,
        TransactionEntity::class,
        FocusSessionEntity::class,
        AiInsightEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class PaDatabase : RoomDatabase() {
    abstract fun notificationDao(): NotificationDao
    abstract fun transactionDao(): TransactionDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun aiInsightDao(): AiInsightDao
}

