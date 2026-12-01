package com.mindful.android.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import com.mindful.android.models.AppInfoItem
import com.mindful.android.ui.routines.AppChecklistDialog

@Composable
fun SettingsSection(
    state: SettingsUiState,
    installedApps: List<AppInfoItem>,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetAccentColor: (String) -> Unit,
    onToggleAmoledDark: () -> Unit,
    onToggleDynamicColors: () -> Unit,
    onSetDefaultHomeTab: (DefaultHomeTab) -> Unit,
    onSetUsageHistoryWeeks: (Int) -> Unit,
    onSetLocaleCode: (String) -> Unit,
    onOpenAutoStartSettings: () -> Unit,
    onToggleExcludedApp: (String) -> Unit,
    onTriggerEmergencyPause: () -> Unit,
    onPrepareBackupExport: ((String) -> Unit) -> Unit,
    onImportBackupJson: (String) -> Unit,
    onResetAllData: () -> Unit,
    onPrepareCrashLogsExport: ((String) -> Unit) -> Unit,
    onStatusMessage: (String?) -> Unit,
    onRefreshCrashLogs: () -> Unit,
    onClearCrashLogs: () -> Unit,
    onLaunchUrl: (String) -> Unit,
) {
    val context = LocalContext.current
    var showExcludedPicker by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            onPrepareBackupExport { json ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onStatusMessage("Backup saved successfully.")
                }.onFailure { err ->
                    onStatusMessage(err.message ?: "Unable to write backup file.")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.readBytes().toString(Charsets.UTF_8)
                } ?: error("Empty backup file.")
            }.onSuccess { json ->
                onImportBackupJson(json)
            }.onFailure { err ->
                onStatusMessage(err.message ?: "Unable to read backup file.")
            }
        }
    }

    val exportCrashLogsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            onPrepareCrashLogsExport { json ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onStatusMessage("Crash logs exported.")
                }.onFailure { err ->
                    onStatusMessage(err.message ?: "Unable to export crash logs.")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Settings & Diagnostics",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("AMOLED Pure Black Dark", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = state.settings.useAmoledDark,
                        onCheckedChange = { onToggleAmoledDark() },
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Dynamic Wallpaper Colors", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.settings.useDynamicColors,
                            onCheckedChange = { onToggleDynamicColors() },
                        )
                    }
                }

                val isAccentCustomizable =
                    !state.settings.useDynamicColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                Text("Accent Color", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MindfulThemePalette.presets.keys.forEach { preset ->
                        FilterChip(
                            selected = state.settings.accentColor == preset,
                            onClick = { onSetAccentColor(preset) },
                            enabled = isAccentCustomizable,
                            label = { Text(preset) },
                        )
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("General & Usage", style = MaterialTheme.typography.titleMedium)

                Text("Default Launch Tab", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DefaultHomeTab.entries.forEach { tab ->
                        FilterChip(
                            selected = state.settings.defaultHomeTab == tab,
                            onClick = { onSetDefaultHomeTab(tab) },
                            label = { Text(tab.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }

                Text("Usage History Retention", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4, 8, 12).forEach { weeks ->
                        FilterChip(
                            selected = state.settings.usageHistoryWeeks == weeks,
                            onClick = { onSetUsageHistoryWeeks(weeks) },
                            label = { Text("${weeks}w") },
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showExcludedPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Excluded Apps (${state.excludedApps.size})")
                }

                Text("Language", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MindfulThemePalette.supportedLocales.forEach { (code, label) ->
                        FilterChip(
                            selected = state.settings.localeCode == code,
                            onClick = { onSetLocaleCode(code) },
                            label = { Text(label) },
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenAutoStartSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("OEM Auto-Start / Keep-Alive Settings")
                }

                Button(
                    onClick = onTriggerEmergencyPause,
                    enabled = state.remainingEmergencyPasses > 0,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Emergency Pause 5m (${state.remainingEmergencyPasses} left today)")
                }

                state.emergencyMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Backup & Reset", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Export or restore settings, restriction rules, groups, bedtime, and wellbeing lists.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { exportBackupLauncher.launch("mindful-backup.json") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Restore")
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Reset")
                    }
                }

                state.statusMessage?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Crash Logs (${state.crashLogs.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row {
                        TextButton(onClick = onRefreshCrashLogs) {
                            Text("Refresh")
                        }
                        if (state.crashLogs.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    exportCrashLogsLauncher.launch("mindful-crash-logs.json")
                                },
                            ) {
                                Text("Export")
                            }
                            TextButton(onClick = onClearCrashLogs) {
                                Text("Clear")
                            }
                        }
                    }
                }

                if (state.crashLogs.isEmpty()) {
                    Text(
                        text = "No crash logs recorded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.crashLogs.take(10).forEach { log ->
                        Text(
                            text = "${log.appVersion}: ${log.error}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("About Mindful", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Version ${state.appVersion.ifBlank { "1.2.0" }} • GPL-2.0 • Native Kotlin + Jetpack Compose",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showChangelogDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Changelog")
                    }
                    OutlinedButton(
                        onClick = { onLaunchUrl("https://github.com/akaMrNagar/Mindful") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Source")
                    }
                    OutlinedButton(
                        onClick = { onLaunchUrl("https://bemindful.vercel.app/privacy") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Privacy")
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Data?") },
            text = {
                Text("This clears all per-app limits, groups, routines, parental controls, and preferences back to defaults.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                    },
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showChangelogDialog) {
        AlertDialog(
            onDismissRequest = { showChangelogDialog = false },
            title = { Text("Mindful Changelogs") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Native Compose Migration", fontWeight = FontWeight.SemiBold)
                    Text(
                        "• Pure Kotlin + Jetpack Compose + Room database\n" +
                            "• Per-App Dashboard with 7-day history & Active Period\n" +
                            "• Protected Access biometric lock & Invincible Mode\n" +
                            "• First-launch Onboarding & JSON Backup / Restore",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text("v1.2.8", fontWeight = FontWeight.SemiBold)
                    Text(
                        "• Quick Focus Tile & session reflection\n" +
                            "• Notification batching schedules & thread open",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showChangelogDialog = false }) {
                    Text("Close")
                }
            },
        )
    }

    if (showExcludedPicker) {
        AppChecklistDialog(
            title = "Excluded from Usage Totals",
            apps = installedApps,
            selectedPackages = state.excludedApps.toSet(),
            onToggleApp = onToggleExcludedApp,
            onDismiss = { showExcludedPicker = false },
        )
    }
}
