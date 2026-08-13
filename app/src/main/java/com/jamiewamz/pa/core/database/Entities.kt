package com.jamiewamz.pa.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notifications",
    indices = [
        Index("postedAt"),
        Index("source"),
        Index("isRead"),
    ],
)
data class AggregatedNotificationEntity(
    @PrimaryKey val stableKey: String,
    val packageName: String,
    val source: NotificationSource,
    val sender: String,
    val title: String,
    val body: String,
    val postedAt: Long,
    val capturedAt: Long,
    val isRead: Boolean = false,
    val isFinancial: Boolean = false,
)

enum class NotificationSource {
    SMS,
    WHATSAPP,
    EMAIL,
    OTHER,
}

@Entity(
    tableName = "transactions",
    indices = [
        Index("occurredAt"),
        Index(value = ["sourceNotificationKey"], unique = true),
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val amountMinor: Long,
    val currency: String,
    val direction: TransactionDirection,
    val counterparty: String,
    val note: String,
    val occurredAt: Long,
    val createdAt: Long,
    val sourceNotificationKey: String? = null,
    val isReviewed: Boolean = false,
)

enum class TransactionDirection {
    INCOME,
    EXPENSE,
}

@Entity(tableName = "focus_sessions", indices = [Index("startsAt")])
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startsAt: Long,
    val endsAt: Long,
    val blockedPackages: String,
    val completedAt: Long? = null,
)

@Entity(tableName = "ai_insights", indices = [Index("createdAt"), Index("kind")])
data class AiInsightEntity(
    @PrimaryKey val id: String,
    val kind: InsightKind,
    val title: String,
    val body: String,
    val createdAt: Long,
    val isDismissed: Boolean = false,
)

enum class InsightKind {
    DAILY_BRIEFING,
    SPENDING_ALERT,
    PRODUCTIVITY,
    AUTOMATION,
    SYSTEM,
}

