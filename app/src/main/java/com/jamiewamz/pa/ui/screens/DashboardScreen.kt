package com.jamiewamz.pa.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jamiewamz.pa.core.database.AggregatedNotificationEntity
import com.jamiewamz.pa.core.database.AiInsightEntity
import com.jamiewamz.pa.core.database.FocusSessionEntity
import com.jamiewamz.pa.ui.FinanceSummary
import com.jamiewamz.pa.ui.components.EmptyState
import com.jamiewamz.pa.ui.components.SectionTitle
import com.jamiewamz.pa.ui.components.formatDateTime
import com.jamiewamz.pa.ui.components.formatMoney

@Composable
fun DashboardScreen(
    finance: FinanceSummary,
    notifications: List<AggregatedNotificationEntity>,
    insights: List<AiInsightEntity>,
    focusSessions: List<FocusSessionEntity>,
    onStartFocus: (String, Int, String) -> Unit,
) {
    var showFocusDialog by remember { mutableStateOf(false) }
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Your day, under control", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Private, encrypted, and entirely on this phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { FinanceHero(finance) }
        item {
            FilledTonalButton(
                onClick = { showFocusDialog = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                androidx.compose.material3.Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null)
                Text("  Start protected focus")
            }
        }
        item {
            SectionTitle(
                title = "Schedule",
                trailing = if (focusSessions.isEmpty()) null else "${focusSessions.size} upcoming",
            )
        }
        if (focusSessions.isEmpty()) {
            item {
                EmptyState(
                    title = "No focus sessions",
                    message = "Start one when you need uninterrupted time.",
                    icon = Icons.Outlined.CenterFocusStrong,
                    modifier = Modifier.padding(vertical = 0.dp),
                )
            }
        } else {
            items(focusSessions.take(3).size) { index ->
                val session = focusSessions[index]
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(session.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Ends ${formatDateTime(session.endsAt)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item { SectionTitle("AI insight") }
        item {
            val insight = insights.firstOrNull()
            Card(
                modifier = Modifier.fillMaxWidth().animateContentSize(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.Icon(Icons.Outlined.AutoAwesome, null)
                        Text(insight?.title ?: "No briefing yet", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        insight?.body?.take(320)
                            ?: "Generate a local briefing from the AI tab after bundling a model.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        item { SectionTitle("Unified inbox", "${notifications.size} recent") }
        if (notifications.isEmpty()) {
            item {
                EmptyState(
                    title = "Inbox is quiet",
                    message = "SMS, WhatsApp, and email alerts appear after notification access is granted.",
                    icon = Icons.Outlined.NotificationsNone,
                    modifier = Modifier.padding(vertical = 0.dp),
                )
            }
        } else {
            items(notifications.take(3).size) { index ->
                val item = notifications[index]
                Column(Modifier.fillMaxWidth()) {
                    Text(item.sender.ifBlank { item.title }, style = MaterialTheme.typography.titleSmall)
                    Text(
                        item.body,
                        maxLines = 2,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showFocusDialog) {
        FocusDialog(
            onDismiss = { showFocusDialog = false },
            onStart = { title, minutes, packages ->
                showFocusDialog = false
                onStartFocus(title, minutes, packages)
            },
        )
    }
}

@Composable
private fun FinanceHero(summary: FinanceSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("This month", style = MaterialTheme.typography.labelLarge)
            Text(
                formatMoney(summary.incomeMinor - summary.expenseMinor),
                style = MaterialTheme.typography.headlineMedium,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Income", style = MaterialTheme.typography.labelMedium)
                    Text(formatMoney(summary.incomeMinor), style = MaterialTheme.typography.titleMedium)
                }
                Column {
                    Text("Spent", style = MaterialTheme.typography.labelMedium)
                    Text(formatMoney(summary.expenseMinor), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusDialog(
    onDismiss: () -> Unit,
    onStart: (String, Int, String) -> Unit,
) {
    var title by remember { mutableStateOf("Deep work") }
    var packages by remember { mutableStateOf("") }
    var duration by remember { mutableFloatStateOf(30f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Protected focus") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Root will temporarily suspend only the packages listed below.")
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Session name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = packages,
                    onValueChange = { packages = it },
                    label = { Text("Package names, comma-separated") },
                    supportingText = { Text("Example: com.instagram.android") },
                    minLines = 2,
                )
                Text("${duration.toInt()} minutes", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = duration,
                    onValueChange = { duration = it },
                    valueRange = 5f..120f,
                    steps = 22,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(title, duration.toInt(), packages) },
                enabled = title.isNotBlank() && packages.isNotBlank(),
            ) { Text("Start") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
