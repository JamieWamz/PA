package com.jamiewamz.pa.feature.finance

import com.jamiewamz.pa.core.database.TransactionDirection
import java.math.BigDecimal
import java.math.RoundingMode

data class ParsedTransaction(
    val amountMinor: Long,
    val currency: String,
    val direction: TransactionDirection,
    val counterparty: String,
    val note: String,
)

/** Conservative parser: uncertain alerts remain notifications for manual review. */
object TransactionParser {
    private val transactionWords = Regex(
        """\b(paid|payment|purchase|spent|sent|withdrawn?|debited?|deducted|received|credited|deposited|refund(?:ed)?)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val expenseWords = Regex(
        """\b(paid|payment|purchase|spent|sent|withdrawn?|debited?|deducted|charged)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val incomeWords = Regex(
        """\b(received|credited|deposited|refund(?:ed)?)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val amountPatterns = listOf(
        Regex(
            """\b(ZMW|USD|EUR|GBP)\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\b""",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            """(?:^|\s)(K|US\$|\$|€|£)\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\b""",
            RegexOption.IGNORE_CASE,
        ),
        Regex(
            """\b([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\s*(ZMW|USD|EUR|GBP)\b""",
            RegexOption.IGNORE_CASE,
        ),
    )
    private val counterpartyPattern = Regex(
        """\b(?:to|from|at)\s+([\p{L}0-9][\p{L}0-9 .&'_-]{1,48}?)(?=\s+(?:on|at|ref|reference|balance|for)\b|[.,;]|$)""",
        RegexOption.IGNORE_CASE,
    )

    fun parse(text: String): ParsedTransaction? {
        val normalized = text.replace(Regex("\\s+"), " ").trim()
        if (normalized.isBlank() || !transactionWords.containsMatchIn(normalized)) return null

        val direction = when {
            expenseWords.containsMatchIn(normalized) -> TransactionDirection.EXPENSE
            incomeWords.containsMatchIn(normalized) -> TransactionDirection.INCOME
            else -> return null
        }

        val amount = findAmount(normalized) ?: return null
        val decimal = amount.number.replace(",", "").toBigDecimalOrNull() ?: return null
        if (decimal <= BigDecimal.ZERO) return null

        return ParsedTransaction(
            amountMinor = decimal.setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2)
                .longValueExact(),
            currency = normalizeCurrency(amount.currency),
            direction = direction,
            counterparty = counterpartyPattern.find(normalized)
                ?.groupValues
                ?.get(1)
                ?.trim()
                .orEmpty()
                .ifBlank { "Unknown" },
            note = normalized.take(MAX_NOTE_LENGTH),
        )
    }

    private fun findAmount(text: String): AmountMatch? {
        amountPatterns.forEachIndexed { index, regex ->
            regex.find(text)?.let { match ->
                return if (index == 2) {
                    AmountMatch(match.groupValues[2], match.groupValues[1])
                } else {
                    AmountMatch(match.groupValues[1], match.groupValues[2])
                }
            }
        }
        return null
    }

    private fun normalizeCurrency(value: String): String = when (value.uppercase()) {
        "K", "ZMW" -> "ZMW"
        "$", "US$", "USD" -> "USD"
        "€", "EUR" -> "EUR"
        "£", "GBP" -> "GBP"
        else -> value.uppercase()
    }

    private data class AmountMatch(val currency: String, val number: String)

    private const val MAX_NOTE_LENGTH = 500
}

