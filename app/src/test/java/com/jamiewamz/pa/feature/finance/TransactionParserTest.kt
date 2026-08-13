package com.jamiewamz.pa.feature.finance

import com.jamiewamz.pa.core.database.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionParserTest {
    @Test
    fun `parses ZMW debit with grouped amount`() {
        val parsed = TransactionParser.parse(
            "You have paid ZMW 1,245.50 to Lusaka Water on 12 Aug. Balance K300.00",
        )

        requireNotNull(parsed)
        assertEquals(124_550L, parsed.amountMinor)
        assertEquals("ZMW", parsed.currency)
        assertEquals(TransactionDirection.EXPENSE, parsed.direction)
        assertEquals("Lusaka Water", parsed.counterparty)
    }

    @Test
    fun `parses kwacha receipt`() {
        val parsed = TransactionParser.parse("You received K 90 from Jamie Wamz. Ref 123")

        requireNotNull(parsed)
        assertEquals(9_000L, parsed.amountMinor)
        assertEquals("ZMW", parsed.currency)
        assertEquals(TransactionDirection.INCOME, parsed.direction)
        assertEquals("Jamie Wamz", parsed.counterparty)
    }

    @Test
    fun `does not turn balance-only or otp alerts into transactions`() {
        assertNull(TransactionParser.parse("Your available balance is ZMW 5,000.00"))
        assertNull(TransactionParser.parse("Your OTP is 123456. Do not share it."))
    }

    @Test
    fun `parses currency after amount`() {
        val parsed = TransactionParser.parse("Your account was credited with 25.99 USD")

        requireNotNull(parsed)
        assertEquals(2_599L, parsed.amountMinor)
        assertEquals("USD", parsed.currency)
        assertEquals(TransactionDirection.INCOME, parsed.direction)
    }
}

