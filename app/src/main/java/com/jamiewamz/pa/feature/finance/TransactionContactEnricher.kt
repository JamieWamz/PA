package com.jamiewamz.pa.feature.finance

import com.jamiewamz.pa.core.database.TransactionEntity
import com.jamiewamz.pa.data.repository.LedgerRepository

class TransactionContactEnricher(
    private val ledger: LedgerRepository,
    private val resolver: CounterpartyResolver,
) {
    suspend fun enrich(items: List<TransactionEntity>): Int {
        var updated = 0
        items.asSequence()
            .filter { it.sourceNotificationKey != null }
            .forEach { transaction ->
                val resolved = resolver.resolve(transaction.counterparty)
                    ?: resolver.resolve(transaction.note)
                if (resolved != null && transaction.counterparty != resolved.ledgerLabel) {
                    ledger.updateCounterparty(transaction.id, resolved.ledgerLabel)
                    updated++
                }
            }
        return updated
    }
}
