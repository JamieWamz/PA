package com.jamiewamz.pa.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.jamiewamz.pa.core.database.AggregatedNotificationEntity
import com.jamiewamz.pa.core.database.NotificationSource
import com.jamiewamz.pa.ui.components.EmptyState
import com.jamiewamz.pa.ui.components.formatDateTime

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InboxScreen(
    notifications: List<AggregatedNotificationEntity>,
    onMarkRead: (String) -> Unit,
) {
    var filter by remember { mutableStateOf<NotificationSource?>(null) }
    val filtered = filter?.let { source -> notifications.filter { it.source == source } }
        ?: notifications
    val haptics = LocalHapticFeedback.current

    Column {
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
        if (filtered.isEmpty()) {
            EmptyState(
                title = "Nothing here yet",
                message = "Grant notification access in Settings. Long-press a message to mark it read.",
                icon = Icons.Outlined.Inbox,
            )
        } else {
            LazyColumn(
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
}

