package com.mindful.android.ui.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.ui.routines.AppChecklistDialog
import com.mindful.android.ui.theme.MindfulAppIcon
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulStatTile
import com.mindful.android.ui.theme.MindfulTokens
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
        MindfulSectionHeader(
            title = "Focus Arena",
            badge = if (state.activeSession != null) "ACTIVE" else "READY",
            badgeColor = if (state.activeSession != null) MindfulTokens.EmeraldGreen else MaterialTheme.colorScheme.primary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MindfulStatTile(
                modifier = Modifier.weight(1f),
                label = "Streak",
                value = "${state.focusMode.currentStreak}d",
                subtitle = "Best ${state.focusMode.longestStreak}d",
                accent = MindfulTokens.AmberYellow,
                icon = Icons.Rounded.LocalFireDepartment,
            )
            MindfulStatTile(
                modifier = Modifier.weight(1f),
                label = "Total Focus",
                value = DateTimeUtils.minutesToTimeStr(state.lifetimeDurationSec / 60),
                subtitle = "${state.successfulCount} done • ${state.failedCount} failed",
                accent = MaterialTheme.colorScheme.primary,
                icon = Icons.Rounded.Timer,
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

            MindfulCard(
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = active.type.displayLabel(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    MindfulPillBadge(
                        text = "RUNNING",
                        color = MindfulTokens.EmeraldGreen,
                    )
                }
                Text(
                    text = DateTimeUtils.secondsToTimeStr(displaySec),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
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
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Complete")
                        }
                    }
                    if (!state.profile.enforceSession || !isFinite) {
                        OutlinedButton(
                            onClick = { onFinishOrGiveUpSession(false) },
                            shape = RoundedCornerShape(10.dp),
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
        } else {
            MindfulCard {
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

                    val selectedApps = remember(installedApps, state.profile.distractingApps) {
                        val selectedSet = state.profile.distractingApps.toSet()
                        installedApps.filter { it.packageName in selectedSet }
                            .distinctBy { it.packageName }
                            .sortedBy { it.name.lowercase() }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Distracting Apps",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            MindfulPillBadge(
                                text = "${state.profile.distractingApps.size} selected",
                                color = if (state.profile.distractingApps.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        OutlinedButton(onClick = { showAppPicker = true }) {
                            Text(if (selectedApps.isEmpty()) "Select Apps" else "Edit List")
                        }
                    }

                    if (selectedApps.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            selectedApps.forEach { app ->
                                Surface(
                                    onClick = { onToggleDistractingApp(app.packageName) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        MindfulAppIcon(
                                            iconBytes = app.iconBytes,
                                            contentDescription = app.name,
                                            size = 20.dp,
                                        )
                                        Text(
                                            text = app.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove ${app.name}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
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
                MindfulCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = session.type.displayLabel(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        MindfulPillBadge(
                            text = when (session.state) {
                                SessionState.ACTIVE -> "ACTIVE"
                                SessionState.SUCCESSFUL -> "COMPLETED"
                                SessionState.FAILED -> "GAVE UP"
                            },
                            color = when (session.state) {
                                SessionState.ACTIVE -> MindfulTokens.EmeraldGreen
                                SessionState.SUCCESSFUL -> MaterialTheme.colorScheme.primary
                                SessionState.FAILED -> MindfulTokens.RoseRed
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

    if (showAppPicker) {
        AppChecklistDialog(
            title = "Distracting Apps",
            apps = installedApps,
            selectedPackages = state.profile.distractingApps.toSet(),
            onToggleApp = onToggleDistractingApp,
            onDismiss = { showAppPicker = false },
        )
    }
}

private fun SessionType.displayLabel(): String =
    name.lowercase()
        .split('_')
        .joinToString(" ") { part ->
            part.replaceFirstChar { ch -> ch.uppercase() }
        }
