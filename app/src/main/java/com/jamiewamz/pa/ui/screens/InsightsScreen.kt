package com.jamiewamz.pa.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jamiewamz.pa.core.database.AiInsightEntity
import com.jamiewamz.pa.ui.AiUiStatus
import com.jamiewamz.pa.ui.components.EmptyState
import com.jamiewamz.pa.ui.components.formatDateTime

@Composable
fun InsightsScreen(
    insights: List<AiInsightEntity>,
    status: AiUiStatus,
    modelBundled: Boolean,
    onGenerate: () -> Unit,
    onDismiss: (String) -> Unit,
) {
    Column {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    Text("  On-device manager", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    if (modelBundled) {
                        "Your briefing is generated locally from encrypted app data. Nothing leaves this phone."
                    } else {
                        "No model is bundled in this build. Add pa-manager.litertlm to the model assets before a release build."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = onGenerate,
                    enabled = modelBundled && status != AiUiStatus.Generating,
                ) {
                    if (status == AiUiStatus.Generating) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 8.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                    Text(if (status == AiUiStatus.Generating) "Thinking locally…" else "Generate briefing")
                }
                AnimatedVisibility(status is AiUiStatus.Error) {
                    Text(
                        (status as? AiUiStatus.Error)?.message.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        if (insights.isEmpty()) {
            EmptyState(
                title = "No insights yet",
                message = "Generated briefings and spending signals will form a private card feed.",
                icon = Icons.Outlined.AutoAwesome,
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(insights, key = { it.id }) { insight ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 16.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(insight.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${insight.kind.name.replace('_', ' ')} · ${formatDateTime(insight.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(onClick = { onDismiss(insight.id) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Dismiss insight")
                                }
                            }
                            Text(
                                insight.body,
                                modifier = Modifier.padding(end = 16.dp, top = 8.dp),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}
