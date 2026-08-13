package com.jamiewamz.pa.feature.finance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneNumberCandidateExtractorTest {
    @Test
    fun `extracts common Zambia mobile formats`() {
        assertEquals(
            "0971234567",
            PhoneNumberCandidateExtractor.find("sent to 097 123 4567 ref 44"),
        )
        assertEquals(
            "+260761234567",
            PhoneNumberCandidateExtractor.find("received from +260-76-123-4567"),
        )
    }

    @Test
    fun `does not mistake amounts and references for phone numbers`() {
        assertNull(PhoneNumberCandidateExtractor.find("Paid ZMW 1200.00 reference 123456789"))
    }
}
