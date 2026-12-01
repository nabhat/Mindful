package com.mindful.android.ui.settings

import android.os.Build
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    onToggleAmoledDark: () -> Unit,
    onToggleDynamicColors: () -> Unit,
    onSetDefaultHomeTab: (DefaultHomeTab) -> Unit,
    onSetUsageHistoryWeeks: (Int) -> Unit,
    onToggleExcludedApp: (String) -> Unit,
    onTriggerEmergencyPause: () -> Unit,
    onRefreshCrashLogs: () -> Unit,
    onClearCrashLogs: () -> Unit,
    onLaunchUrl: (String) -> Unit,
) {
    var showExcludedPicker by remember { mutableStateOf(false) }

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
