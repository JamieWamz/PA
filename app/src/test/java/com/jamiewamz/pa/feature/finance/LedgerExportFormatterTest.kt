package com.jamiewamz.pa.feature.finance

import com.jamiewamz.pa.core.database.TransactionDirection
import com.jamiewamz.pa.core.database.TransactionEntity
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerExportFormatterTest {
    @Test
    fun `csv preserves amounts and escapes user text`() {
        val csv = LedgerExportFormatter.csv(
            listOf(
                TransactionEntity(
                    id = "one",
                    amountMinor = 12_345,
                    currency = "ZMW",
                    direction = TransactionDirection.EXPENSE,
                    counterparty = "Jamie, \"Wamz\"",
                    note = "Lunch\nmeeting",
                    occurredAt = 1_700_000_000_000,
                    createdAt = 1_700_000_000_000,
                    sourceNotificationKey = "sms:1",
                    isReviewed = true,
                ),
            ),
        )

        assertTrue(csv.startsWith("occurred_at,direction,amount"))
        assertTrue(csv.contains("\"expense\",\"123.45\",\"ZMW\""))
        assertTrue(csv.contains("\"Jamie, \"\"Wamz\"\"\""))
        assertTrue(csv.contains("\"Lunch\nmeeting\""))
        assertTrue(csv.contains("\"true\",\"sms:1\""))
    }
}
