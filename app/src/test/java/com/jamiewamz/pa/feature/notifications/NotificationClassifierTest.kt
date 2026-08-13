package com.jamiewamz.pa.feature.notifications

import com.jamiewamz.pa.core.database.NotificationSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationClassifierTest {
    @Test
    fun `supports target messaging and email applications`() {
        assertEquals(
            NotificationSource.SMS,
            NotificationClassifier.classify("com.samsung.android.messaging"),
        )
        assertEquals(NotificationSource.WHATSAPP, NotificationClassifier.classify("com.whatsapp"))
        assertEquals(NotificationSource.EMAIL, NotificationClassifier.classify("com.google.android.gm"))
        assertTrue(NotificationClassifier.isSupported("com.microsoft.office.outlook"))
    }

    @Test
    fun `rejects applications outside the local inbox allowlist`() {
        assertEquals(NotificationSource.OTHER, NotificationClassifier.classify("com.example.social"))
        assertFalse(NotificationClassifier.isSupported("com.example.social"))
    }
}
