package com.mindful.android.ui.focus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.utils.DateTimeUtils
import kotlin.math.max

@Composable
fun FocusTab(
    state: FocusUiState,
    installedApps: List<AppInfoItem>,
    onSelectSessionType: (SessionType) -> Unit,
    onSelectDurationSec: (Int) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onToggleEnforce: (Boolean) -> Unit,
    onToggleDistractingApp: (String) -> Unit,
    onStartSession: () -> Unit,
    onUpdateReflection: (String) -> Unit,
    onFinishOrGiveUpSession: (Boolean) -> Unit,
) {
    var showAppPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Focus Mode",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FocusStatCard(
                modifier = Modifier.weight(1f),
                title = "Current Streak",
                value = "${state.focusMode.currentStreak}d",
                subtitle = "Best ${state.focusMode.longestStreak}d",
            )
            FocusStatCard(
                modifier = Modifier.weight(1f),
                title = "Total Focus",
                value = DateTimeUtils.minutesToTimeStr(state.lifetimeDurationSec / 60),
                subtitle = "${state.successfulCount} done • ${state.failedCount} failed",
            )
        }

        val active = state.activeSession
        if (active != null) {
            val isFinite = active.durationSecs > 0
            val displaySec = if (isFinite) {
                max(0, active.durationSecs - state.elapsedTimeSec)
            } else {
                state.elapsedTimeSec
            }
            val progress = if (isFinite && active.durationSecs > 0) {
                (state.elapsedTimeSec.toFloat() / active.durationSecs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Active: ${active.type.displayLabel()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = DateTimeUtils.secondsToTimeStr(displaySec),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (isFinite) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    OutlinedTextField(
                        value = active.reflection,
                        onValueChange = onUpdateReflection,
                        label = { Text("Session reflection") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!isFinite) {
                            Button(
                                onClick = { onFinishOrGiveUpSession(true) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Complete")
                            }
                        }
                        if (!state.profile.enforceSession || !isFinite) {
                            OutlinedButton(
                                onClick = { onFinishOrGiveUpSession(false) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Give Up")
                            }
                        } else {
                            Text(
                                text = "Enforced session active until timer ends.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Session Type", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SessionType.entries.forEach { type ->
                            FilterChip(
                                selected = state.focusMode.sessionType == type,
                                onClick = { onSelectSessionType(type) },
                                label = { Text(type.displayLabel()) },
                            )
                        }
                    }

                    Text("Duration", style = MaterialTheme.typography.titleSmall)
                    val presetsMin = listOf(0, 15, 25, 45, 60, 90, 120)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presetsMin.forEach { mins ->
                            val sec = mins * 60
                            FilterChip(
                                selected = state.profile.sessionDurationSec == sec,
                                onClick = { onSelectDurationSec(sec) },
                                label = {
                                    Text(if (mins == 0) "Stopwatch" else DateTimeUtils.minutesToTimeStr(mins))
                                },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Enable Do Not Disturb", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.profile.shouldStartDnd,
                            onCheckedChange = onToggleDnd,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Enforce session (lock give up)", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.profile.enforceSession,
                            onCheckedChange = onToggleEnforce,
                        )
                    }

                    OutlinedButton(
                        onClick = { showAppPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Distracting Apps (${state.profile.distractingApps.size} selected)")
                    }

                    Button(
                        onClick = onStartSession,
                        enabled = state.profile.distractingApps.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Start Focus Session")
                    }

                    if (state.profile.distractingApps.isEmpty()) {
                        Text(
                            text = "Select at least one distracting app to start.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Text(
            text = "Recent Sessions",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )

        if (state.recentSessions.isEmpty()) {
            Text(
                text = "No focus sessions recorded yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            state.recentSessions.take(20).forEach { session ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = session.type.displayLabel(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = when (session.state) {
                                    SessionState.ACTIVE -> "Active"
                                    SessionState.SUCCESSFUL -> "Completed"
                                    SessionState.FAILED -> "Gave up"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (session.state == SessionState.SUCCESSFUL) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        Text(
                            text = DateTimeUtils.secondsToTimeStr(session.durationSecs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (session.reflection.isNotBlank()) {
                            Text(
                                text = session.reflection,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAppPicker) {
        DistractingAppsPickerDialog(
            apps = installedApps,
            selectedPackages = state.profile.distractingApps.toSet(),
            onToggleApp = onToggleDistractingApp,
            onDismiss = { showAppPicker = false },
        )
    }
}

@Composable
private fun FocusStatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DistractingAppsPickerDialog(
    apps: List<AppInfoItem>,
    selectedPackages: Set<String>,
    onToggleApp: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        apps.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }.sortedBy { it.name.lowercase() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Distracting Apps") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search apps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = app.packageName in selectedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleApp(app.packageName) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleApp(app.packageName) },
                            )
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

private fun SessionType.displayLabel(): String =
    name.lowercase()
        .split('_')
        .joinToString(" ") { part ->
            part.replaceFirstChar { ch -> ch.uppercase() }
        }
