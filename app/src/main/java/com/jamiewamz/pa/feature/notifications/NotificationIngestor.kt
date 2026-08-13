package com.jamiewamz.pa.feature.notifications

import com.jamiewamz.pa.core.database.AggregatedNotificationEntity
import com.jamiewamz.pa.core.database.TransactionEntity
import com.jamiewamz.pa.data.repository.LedgerRepository
import com.jamiewamz.pa.data.repository.NotificationRepository
import com.jamiewamz.pa.feature.finance.TransactionParser
import com.jamiewamz.pa.feature.finance.CounterpartyResolver
import java.nio.charset.StandardCharsets
import java.util.UUID

data class IngestionResult(
    val notificationInserted: Boolean,
    val transactionInserted: Boolean,
)

/** Owns idempotent notification and derived-transaction persistence. */
class NotificationIngestor(
    private val notifications: NotificationRepository,
    private val ledger: LedgerRepository,
    private val counterpartyResolver: CounterpartyResolver,
) {
    suspend fun ingest(
        notification: AggregatedNotificationEntity,
        transactionText: String? = null,
    ): IngestionResult {
        val parsed = transactionText?.let(TransactionParser::parse)
        val item = notification.copy(isFinancial = parsed != null)
        val inserted = notifications.store(item)
        if (!inserted || parsed == null) return IngestionResult(inserted, false)

        val resolved = counterpartyResolver.resolve(parsed.counterparty)
            ?: counterpartyResolver.resolve(parsed.note)
        val transactionInserted = ledger.addIfAbsent(
            TransactionEntity(
                id = stableUuid(item.stableKey),
                amountMinor = parsed.amountMinor,
                currency = parsed.currency,
                direction = parsed.direction,
                counterparty = resolved?.ledgerLabel ?: parsed.counterparty,
                note = parsed.note,
                occurredAt = item.postedAt,
                createdAt = System.currentTimeMillis(),
                sourceNotificationKey = item.stableKey,
            ),
        )
        return IngestionResult(true, transactionInserted)
    }

    private fun stableUuid(key: String): String = UUID.nameUUIDFromBytes(
        key.toByteArray(StandardCharsets.UTF_8),
    ).toString()
}
