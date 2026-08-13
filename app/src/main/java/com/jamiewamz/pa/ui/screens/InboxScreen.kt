package com.jamiewamz.pa.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.jamiewamz.pa.core.database.AggregatedNotificationEntity
import com.jamiewamz.pa.core.database.NotificationSource
import com.jamiewamz.pa.ui.SmsImportUiStatus
import com.jamiewamz.pa.ui.components.EmptyState
import com.jamiewamz.pa.ui.components.formatDateTime

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InboxScreen(
    notifications: List<AggregatedNotificationEntity>,
    smsImportStatus: SmsImportUiStatus,
    onImportSms: () -> Unit,
    onSmsPermissionDenied: () -> Unit,
    onMarkRead: (String) -> Unit,
) {
    var filter by remember { mutableStateOf<NotificationSource?>(null) }
    var query by remember { mutableStateOf("") }
    val normalizedQuery = query.trim()
    val filtered = notifications.filter { item ->
        (filter == null || item.source == filter) &&
            (
                normalizedQuery.isBlank() ||
                    item.sender.contains(normalizedQuery, ignoreCase = true) ||
                    item.title.contains(normalizedQuery, ignoreCase = true) ||
                    item.body.contains(normalizedQuery, ignoreCase = true)
                )
    }
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    var showSmsRationale by remember { mutableStateOf(false) }
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onImportSms() else onSmsPermissionDenied()
    }

    Column {
        SmsImportCard(
            status = smsImportStatus,
            onImport = {
                if (
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    onImportSms()
                } else {
                    showSmsRationale = true
                }
            },
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(120) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            label = { Text("Search indexed messages") },
            singleLine = true,
            leadingIcon = { androidx.compose.material3.Icon(Icons.Outlined.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        androidx.compose.material3.Icon(Icons.Outlined.Close, "Clear search")
                    }
                }
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All") })
            NotificationSource.entries.filter { it != NotificationSource.OTHER }.forEach { source ->
                FilterChip(
                    selected = filter == source,
                    onClick = { filter = source },
                    label = { Text(source.name.lowercase().replaceFirstChar(Char::titlecase)) },
                )
            }
        }
        Text(
            "${filtered.size} of ${notifications.size} messages",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (filtered.isEmpty()) {
            EmptyState(
                title = if (notifications.isEmpty()) "Nothing here yet" else "No matching messages",
                message = if (notifications.isEmpty()) {
                    "Grant notification access in Settings or import existing SMS history."
                } else {
                    "Try a different search term or source filter."
                },
                icon = Icons.Outlined.Inbox,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.stableKey }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = { if (!item.isRead) onMarkRead(item.stableKey) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onMarkRead(item.stableKey)
                            },
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.isRead) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    item.sender.ifBlank { item.title },
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    item.source.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (item.title.isNotBlank() && item.title != item.sender) {
                                Text(item.title, style = MaterialTheme.typography.labelLarge)
                            }
                            Text(item.body, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                formatDateTime(item.postedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSmsRationale) {
        AlertDialog(
            onDismissRequest = { showSmsRationale = false },
            title = { Text("Import existing SMS?") },
            text = {
                Text(
                    "PA will read up to the latest 2,000 received text messages once, index them in its encrypted database, and parse transaction alerts. Nothing is uploaded or modified in Messages.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSmsRationale = false
                        smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
                    },
                ) { Text("Allow and import") }
            },
            dismissButton = {
                TextButton(onClick = { showSmsRationale = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SmsImportCard(status: SmsImportUiStatus, onImport: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Icon(Icons.Outlined.Sync, contentDescription = null)
                Text("Index existing messages", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                when (status) {
                    SmsImportUiStatus.Idle ->
                        "Import received SMS history now. Visible WhatsApp and email alerts are indexed when notification access connects."
                    SmsImportUiStatus.Importing -> "Reading and encrypting SMS history locally…"
                    is SmsImportUiStatus.Complete -> with(status.summary) {
                        "$importedMessages new messages indexed, $importedTransactions transactions found, $alreadyIndexed already present."
                    }
                    SmsImportUiStatus.PermissionDenied ->
                        "SMS access was not granted. Notification indexing will continue normally."
                    is SmsImportUiStatus.Error -> status.message
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Button(
                onClick = onImport,
                enabled = status != SmsImportUiStatus.Importing,
            ) {
                if (status == SmsImportUiStatus.Importing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Text("  Importing…")
                } else {
                    Text(if (status is SmsImportUiStatus.Complete) "Check for new SMS" else "Import SMS history")
                }
            }
        }
    }
}
