package com.mindful.android.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import com.mindful.android.models.AppInfoItem
import com.mindful.android.ui.routines.AppChecklistDialog
import com.mindful.android.ui.theme.MindfulActionButton
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulListRow
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulToggleRow
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.ui.theme.OneUiBottomDialog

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
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MindfulSectionHeader(
            title = "Appearance",
            badge = "v${state.appVersion.ifBlank { "1.2.0" }}",
        )
        MindfulGroupedBlock {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Theme Mode",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        MindfulChip(
                            label = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                            selected = state.settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                        )
                    }
                }
            }

            MindfulInsetDivider()

            MindfulToggleRow(
                title = "AMOLED Pure Black Dark",
                checked = state.settings.useAmoledDark,
                onCheckedChange = { onToggleAmoledDark() },
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MindfulInsetDivider()
                MindfulToggleRow(
                    title = "Dynamic Wallpaper Colors",
                    checked = state.settings.useDynamicColors,
                    onCheckedChange = { onToggleDynamicColors() },
                )
            }

            MindfulInsetDivider()

            val isAccentCustomizable =
                !state.settings.useDynamicColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Accent Color",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MindfulThemePalette.presets.keys.forEach { preset ->
                        MindfulChip(
                            label = preset,
                            selected = state.settings.accentColor == preset,
                            enabled = isAccentCustomizable,
                            onClick = { onSetAccentColor(preset) },
                        )
                    }
                }
            }
        }

        MindfulSectionHeader(title = "General & Usage")
        MindfulGroupedBlock {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Default Launch Tab",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DefaultHomeTab.entries.forEach { tab ->
                        MindfulChip(
                            label = tab.name.lowercase().replaceFirstChar { it.uppercase() },
                            selected = state.settings.defaultHomeTab == tab,
                            onClick = { onSetDefaultHomeTab(tab) },
                        )
                    }
                }
            }

            MindfulInsetDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Usage History Retention",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4, 8, 12).forEach { weeks ->
                        MindfulChip(
                            label = "${weeks}w",
                            selected = state.settings.usageHistoryWeeks == weeks,
                            onClick = { onSetUsageHistoryWeeks(weeks) },
                        )
                    }
                }
            }

            MindfulInsetDivider()

            MindfulListRow(
                title = "Excluded Apps",
                subtitle = "Apps omitted from daily totals",
                trailingText = "${state.excludedApps.size} selected",
                showChevron = true,
                onClick = { showExcludedPicker = true },
            )

            MindfulInsetDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Language",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MindfulThemePalette.supportedLocales.forEach { (code, label) ->
                        MindfulChip(
                            label = label,
                            selected = state.settings.localeCode == code,
                            onClick = { onSetLocaleCode(code) },
                        )
                    }
                }
            }

            MindfulInsetDivider()

            MindfulListRow(
                title = "OEM Auto-Start & Keep-Alive",
                subtitle = "Prevent battery saver from stopping guardians",
                showChevron = true,
                onClick = onOpenAutoStartSettings,
            )

            MindfulInsetDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MindfulActionButton(
                    text = "Emergency Pause 5m (${state.remainingEmergencyPasses} left today)",
                    onClick = onTriggerEmergencyPause,
                    accent = MindfulTokens.AmberYellow,
                    enabled = state.remainingEmergencyPasses > 0,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.emergencyMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        MindfulSectionHeader(title = "Backup & Reset")
        MindfulCard {
            Text(
                text = "Export or restore settings, restriction rules, groups, bedtime, and wellbeing lists.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MindfulActionButton(
                    text = "Export",
                    onClick = { exportBackupLauncher.launch("mindful-backup.json") },
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                MindfulActionButton(
                    text = "Restore",
                    onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                MindfulActionButton(
                    text = "Reset",
                    onClick = { showResetConfirm = true },
                    filled = false,
                    accent = MindfulTokens.RoseRed,
                    modifier = Modifier.weight(1f),
                )
            }
            state.statusMessage?.let { status ->
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        MindfulSectionHeader(title = "Crash Logs (${state.crashLogs.size})")
        MindfulCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MindfulChip(
                    label = "Refresh",
                    selected = false,
                    onClick = onRefreshCrashLogs,
                )
                if (state.crashLogs.isNotEmpty()) {
                    MindfulChip(
                        label = "Export",
                        selected = false,
                        onClick = { exportCrashLogsLauncher.launch("mindful-crash-logs.json") },
                    )
                    MindfulChip(
                        label = "Clear",
                        selected = false,
                        accent = MindfulTokens.RoseRed,
                        onClick = onClearCrashLogs,
                    )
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

        MindfulSectionHeader(title = "About Mindful")
        MindfulGroupedBlock {
            MindfulListRow(
                title = "Version ${state.appVersion.ifBlank { "1.2.0" }}",
                subtitle = "GPL-2.0 • Native Kotlin + Jetpack Compose",
            )
            MindfulInsetDivider()
            MindfulListRow(
                title = "Changelogs",
                showChevron = true,
                onClick = { showChangelogDialog = true },
            )
            MindfulInsetDivider()
            MindfulListRow(
                title = "Source Repository",
                showChevron = true,
                onClick = { onLaunchUrl("https://github.com/akaMrNagar/Mindful") },
            )
            MindfulInsetDivider()
            MindfulListRow(
                title = "Privacy Policy",
                showChevron = true,
                onClick = { onLaunchUrl("https://bemindful.vercel.app/privacy") },
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showResetConfirm) {
        OneUiBottomDialog(onDismissRequest = { showResetConfirm = false }) {
            Text(
                text = "Reset All Data?",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "This clears all per-app limits, groups, routines, parental controls, and preferences back to defaults.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MindfulActionButton(
                    text = "Cancel",
                    onClick = { showResetConfirm = false },
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                MindfulActionButton(
                    text = "Reset",
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                    },
                    accent = MindfulTokens.RoseRed,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showChangelogDialog) {
        OneUiBottomDialog(onDismissRequest = { showChangelogDialog = false }) {
            Text(
                text = "Mindful Changelogs",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Native Compose & One UI", fontWeight = FontWeight.SemiBold)
                Text(
                    "• Pure Kotlin + Jetpack Compose + Room database\n" +
                        "• Regain-style X-day app, website & setting Hard Blocks\n" +
                        "• Samsung One UI CollapsingToolbar, SwitchBar & 26dp Focus Blocks\n" +
                        "• Dynamic Device Admin uninstall protection during Hard Blocks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("v1.2.8", fontWeight = FontWeight.SemiBold)
                Text(
                    "• Quick Focus Tile & session reflection\n" +
                        "• Notification batching schedules & thread open",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MindfulActionButton(
                text = "Close",
                onClick = { showChangelogDialog = false },
                modifier = Modifier.fillMaxWidth(),
            )
        }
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
