package com.jamiewamz.pa.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jamiewamz.pa.core.database.TransactionDirection
import com.jamiewamz.pa.core.database.TransactionEntity
import com.jamiewamz.pa.feature.finance.LedgerExportFormat
import com.jamiewamz.pa.ui.FinanceSummary
import com.jamiewamz.pa.ui.components.EmptyState
import com.jamiewamz.pa.ui.components.formatDateTime
import com.jamiewamz.pa.ui.components.formatMoney
import java.time.LocalDate

@Composable
fun LedgerScreen(
    transactions: List<TransactionEntity>,
    summary: FinanceSummary,
    onAdd: (String, String, TransactionDirection, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onExport: (android.net.Uri, LedgerExportFormat) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<TransactionEntity?>(null) }
    var showExport by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var directionFilter by remember { mutableStateOf<TransactionDirection?>(null) }
    val normalizedQuery = query.trim()
    val filteredTransactions = transactions.filter { transaction ->
        (directionFilter == null || transaction.direction == directionFilter) &&
            (
                normalizedQuery.isBlank() ||
                    transaction.counterparty.contains(normalizedQuery, ignoreCase = true) ||
                    transaction.note.contains(normalizedQuery, ignoreCase = true) ||
                    transaction.currency.contains(normalizedQuery, ignoreCase = true) ||
                    transaction.amountMinor.toString().contains(normalizedQuery)
                )
    }
    val exportDate = remember { LocalDate.now().toString() }
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(LedgerExportFormat.PDF.mimeType),
    ) { uri -> uri?.let { onExport(it, LedgerExportFormat.PDF) } }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(LedgerExportFormat.CSV.mimeType),
    ) { uri -> uri?.let { onExport(it, LedgerExportFormat.CSV) } }
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("This month", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${transactions.size} saved transactions",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = { showExport = true },
                enabled = transactions.isNotEmpty(),
            ) {
                Icon(Icons.Outlined.FileDownload, contentDescription = null)
                Text("  Export")
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SummaryTile(
                label = "Income",
                value = formatMoney(summary.incomeMinor),
                modifier = Modifier.weight(1f),
                positive = true,
            )
            SummaryTile(
                label = "Spent",
                value = formatMoney(summary.expenseMinor),
                modifier = Modifier.weight(1f),
                positive = false,
            )
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(120) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            label = { Text("Search ledger") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Outlined.Close, "Clear search")
                    }
                }
            },
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = directionFilter == null,
                onClick = { directionFilter = null },
                label = { Text("All") },
            )
            FilterChip(
                selected = directionFilter == TransactionDirection.INCOME,
                onClick = { directionFilter = TransactionDirection.INCOME },
                label = { Text("Income") },
            )
            FilterChip(
                selected = directionFilter == TransactionDirection.EXPENSE,
                onClick = { directionFilter = TransactionDirection.EXPENSE },
                label = { Text("Expenses") },
            )
        }
        Text(
            "${filteredTransactions.size} of ${transactions.size} transactions",
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (filteredTransactions.isEmpty()) {
            EmptyState(
                title = if (transactions.isEmpty()) "No transactions" else "No matching transactions",
                message = if (transactions.isEmpty()) {
                    "Add one manually or let transaction SMS alerts populate the ledger."
                } else {
                    "Try a different search term or direction filter."
                },
                icon = Icons.Outlined.AccountBalanceWallet,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredTransactions, key = { it.id }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(item.counterparty, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    formatDateTime(item.occurredAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (item.sourceNotificationKey != null && !item.isReviewed) {
                                    Text(
                                        "Detected automatically · review recommended",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            }
                            Text(
                                (if (item.direction == TransactionDirection.INCOME) "+" else "−") +
                                    formatMoney(item.amountMinor, item.currency),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (item.direction == TransactionDirection.INCOME) {
                                    Color(0xFF16866E)
                                } else MaterialTheme.colorScheme.error,
                            )
                            IconButton(onClick = { deleteTarget = item }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete transaction")
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(androidx.compose.ui.Alignment.End).padding(20.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add transaction")
        }
    }

    if (showExport) {
        AlertDialog(
            onDismissRequest = { showExport = false },
            title = { Text("Export transaction history") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose a format. Android will ask where to save the file.")
                    OutlinedButton(
                        onClick = {
                            showExport = false
                            pdfLauncher.launch("PA-transactions-$exportDate.pdf")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("PDF statement") }
                    OutlinedButton(
                        onClick = {
                            showExport = false
                            csvLauncher.launch("PA-transactions-$exportDate.csv")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("CSV spreadsheet") }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showExport = false }) { Text("Cancel") }
            },
        )
    }

    if (showAdd) {
        AddTransactionDialog(
            onDismiss = { showAdd = false },
            onAdd = { amount, currency, direction, counterparty, note ->
                showAdd = false
                onAdd(amount, currency, direction, counterparty, note)
            },
        )
    }
    deleteTarget?.let { transaction ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete transaction?") },
            text = { Text("This removes ${formatMoney(transaction.amountMinor, transaction.currency)} from the encrypted ledger.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    onDelete(transaction.id)
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier, positive: Boolean) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (positive) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun AddTransactionDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, TransactionDirection, String, String) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("ZMW") }
    var direction by remember { mutableStateOf(TransactionDirection.EXPENSE) }
    var counterparty by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    TransactionDirection.entries.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = direction == item,
                            onClick = { direction = item },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                            label = { Text(item.name.lowercase().replaceFirstChar(Char::titlecase)) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { char -> char.isDigit() || char == '.' || char == ',' } },
                        modifier = Modifier.weight(1f),
                        label = { Text("Amount") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = currency,
                        onValueChange = { currency = it.take(3) },
                        modifier = Modifier.weight(.55f),
                        label = { Text("Currency") },
                        singleLine = true,
                    )
                }
                OutlinedTextField(
                    value = counterparty,
                    onValueChange = { counterparty = it },
                    label = { Text("Counterparty") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note") },
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(amount, currency, direction, counterparty, note) },
                enabled = amount.isNotBlank() && currency.length == 3,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
