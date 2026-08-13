package com.jamiewamz.pa.feature.notifications

import com.jamiewamz.pa.core.database.NotificationSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsImportMapperTest {
    @Test
    fun `maps historical SMS with a stable key and original time`() {
        val notification = SmsImportMapper.toNotification(
            SmsImportRecord(
                providerId = 42,
                sender = "  Zanaco  ",
                body = "You paid ZMW 10.00",
                occurredAt = 123_456L,
            ),
        )

        assertEquals("sms-history:42", notification.stableKey)
        assertEquals(NotificationSource.SMS, notification.source)
        assertEquals("Zanaco", notification.sender)
        assertEquals(123_456L, notification.postedAt)
        assertEquals(123_456L, notification.capturedAt)
        assertTrue(notification.isRead)
    }

    @Test
    fun `normalizes and bounds imported message content`() {
        val notification = SmsImportMapper.toNotification(
            SmsImportRecord(
                providerId = 7,
                sender = "   ",
                body = "line one\n\nline two " + "x".repeat(5_000),
                occurredAt = 0,
            ),
            now = 999L,
        )

        assertEquals("Unknown sender", notification.sender)
        assertTrue(notification.body.startsWith("line one line two"))
        assertEquals(4_000, notification.body.length)
        assertEquals(999L, notification.postedAt)
    }
}
