package com.jamiewamz.pa.ui.screens

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.jamiewamz.pa.BuildConfig
import com.jamiewamz.pa.core.settings.AppSettings
import com.jamiewamz.pa.core.settings.ThemeMode
import com.jamiewamz.pa.ui.RootStatus
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    rootStatus: RootStatus,
    onBiometricChanged: (Boolean) -> Unit,
    onLockTimeoutChanged: (Long) -> Unit,
    onThemeChanged: (ThemeMode) -> Unit,
    onDailyBriefingChanged: (Boolean, Int) -> Unit,
    onContactsGranted: () -> Unit,
    onCheckRoot: () -> Unit,
) {
    val context = LocalContext.current
    var notificationAccess by remember { mutableStateOf(hasNotificationAccess(context)) }
    var usageAccess by remember { mutableStateOf(hasUsageAccess(context)) }
    var contactsAccess by remember { mutableStateOf(hasContactsAccess(context)) }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        contactsAccess = granted
        if (granted) onContactsGranted()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationAccess = hasNotificationAccess(context)
        usageAccess = hasUsageAccess(context)
        contactsAccess = hasContactsAccess(context)
    }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsCard(Icons.Outlined.Lock, "App security") {
                SettingSwitch(
                    title = "Biometric gate",
                    subtitle = "Allow fingerprint, face, or device credential",
                    checked = appSettings.biometricEnabled,
                    onCheckedChange = onBiometricChanged,
                )
                Text("Lock after leaving", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0L to "Now", 30_000L to "30 sec", 300_000L to "5 min").forEach { option ->
                        FilterChip(
                            selected = appSettings.lockTimeoutMillis == option.first,
                            onClick = { onLockTimeoutChanged(option.first) },
                            enabled = appSettings.biometricEnabled,
                            label = { Text(option.second) },
                        )
                    }
                }
            }
        }
        item {
            SettingsCard(Icons.Outlined.Palette, "Appearance") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = appSettings.themeMode == mode,
                            onClick = { onThemeChanged(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                            label = { Text(mode.name.lowercase().replaceFirstChar(Char::titlecase)) },
                        )
                    }
                }
            }
        }
        item {
            var selectedHour by remember(appSettings.dailyBriefingHour) {
                mutableFloatStateOf(appSettings.dailyBriefingHour.toFloat())
            }
            SettingsCard(Icons.Outlined.Schedule, "Daily AI briefing") {
                SettingSwitch(
                    title = "Scheduled local briefing",
                    subtitle = "Generate an on-device summary once a day",
                    checked = appSettings.dailyBriefingEnabled,
                    onCheckedChange = {
                        onDailyBriefingChanged(it, selectedHour.roundToInt())
                    },
                )
                Text(
                    "Run around ${formatHour(selectedHour.roundToInt())}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = selectedHour,
                    onValueChange = { selectedHour = it },
                    onValueChangeFinished = {
                        onDailyBriefingChanged(true, selectedHour.roundToInt())
                    },
                    valueRange = 0f..23f,
                    steps = 22,
                    enabled = appSettings.dailyBriefingEnabled,
                )
                Text(
                    "Android may defer the exact time to protect battery. Generation remains fully offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            SettingsCard(Icons.Outlined.Notifications, "Local data access") {
                PermissionRow(
                    title = "Notification access",
                    granted = notificationAccess,
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                )
                PermissionRow(
                    title = "Usage access",
                    granted = usageAccess,
                    onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                )
                PermissionRow(
                    title = "Contacts for transaction names",
                    granted = contactsAccess,
                    onClick = {
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                )
                Text(
                    "Internet access is available, but PA has no telemetry or cloud sync. Captured data remains in the encrypted local database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            SettingsCard(Icons.Outlined.AdminPanelSettings, "Root automation") {
                Text(
                    "Root is optional. PA executes only typed, validated focus commands and restores suspended apps when a session ends.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = onCheckRoot,
                    enabled = rootStatus != RootStatus.CHECKING,
                ) {
                    Text(
                        when (rootStatus) {
                            RootStatus.UNKNOWN -> "Check root access"
                            RootStatus.CHECKING -> "Checking…"
                            RootStatus.AVAILABLE -> "Root available"
                            RootStatus.UNAVAILABLE -> "Root unavailable · retry"
                        },
                    )
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PA ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Offline-first personal manager · arm64 build",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("  $title", style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                if (granted) "Granted" else "Not granted",
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        OutlinedButton(onClick = onClick) { Text(if (granted) "Manage" else "Grant") }
    }
}

private fun hasNotificationAccess(context: Context): Boolean =
    context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

private fun hasUsageAccess(context: Context): Boolean = context.getSystemService(AppOpsManager::class.java)
    .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) ==
    AppOpsManager.MODE_ALLOWED

private fun hasContactsAccess(context: Context): Boolean = ContextCompat.checkSelfPermission(
    context,
    Manifest.permission.READ_CONTACTS,
) == PackageManager.PERMISSION_GRANTED

private fun formatHour(hour: Int): String {
    val normalized = hour.coerceIn(0, 23)
    val displayHour = when (val value = normalized % 12) {
        0 -> 12
        else -> value
    }
    return "$displayHour:00 ${if (normalized < 12) "AM" else "PM"}"
}
