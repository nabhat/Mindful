package com.mindful.android.ui.focus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.sp
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.ui.routines.AppChecklistDialog
import com.mindful.android.ui.theme.MindfulActionButton
import com.mindful.android.ui.theme.MindfulAppIcon
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulListRow
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulRingGauge
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulTextField
import com.mindful.android.ui.theme.MindfulToggleRow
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
    val active = state.activeSession

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // --- Samsung One UI Viewing Area (Focus Dial & Streak Overview) ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val isFiniteActive = active != null && active.durationSecs > 0
            val ringProgress = when {
                active == null -> 1f
                isFiniteActive -> (1f - (state.elapsedTimeSec.toFloat() / active.durationSecs.toFloat())).coerceIn(0.02f, 1f)
                else -> 0.65f
            }
            val heroClockText = when {
                active != null && isFiniteActive -> DateTimeUtils.secondsToTimeStr(
                    max(0, active.durationSecs - state.elapsedTimeSec),
                )
                active != null -> DateTimeUtils.secondsToTimeStr(state.elapsedTimeSec)
                state.profile.sessionDurationSec > 0 -> DateTimeUtils.secondsToTimeStr(state.profile.sessionDurationSec)
                else -> "∞"
            }

            MindfulPillBadge(
                text = if (active != null) {
                    "${active.type.displayLabel()} • Running"
                } else {
                    "${state.focusMode.sessionType.displayLabel()} • Ready"
                },
                color = if (active != null) MindfulTokens.EmeraldGreen else MaterialTheme.colorScheme.primary,
            )

            MindfulRingGauge(
                progress = ringProgress,
                size = 204.dp,
                strokeWidth = 12.dp,
                accent = if (active != null) MindfulTokens.EmeraldGreen else MaterialTheme.colorScheme.primary,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = heroClockText,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Text(
                        text = if (active != null) {
                            if (state.profile.enforceSession && isFiniteActive) "Strictly Enforced" else "Tap below to finish"
                        } else if (state.profile.sessionDurationSec == 0) {
                            "Open Stopwatch"
                        } else {
                            "${state.profile.distractingApps.size} apps shielded"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = MindfulTokens.AmberYellow,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${state.focusMode.currentStreak}d streak • Best ${state.focusMode.longestStreak}d",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${DateTimeUtils.minutesToTimeStr(state.lifetimeDurationSec / 60)} • ${state.successfulCount} done",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // --- Samsung One UI Interaction Area ---
        if (active != null) {
            val isFinite = active.durationSecs > 0
            MindfulCard {
                MindfulTextField(
                    value = active.reflection,
                    onValueChange = onUpdateReflection,
                    label = "Session Reflection",
                    placeholder = "What are you focusing on?",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!isFinite) {
                        MindfulActionButton(
                            text = "Complete",
                            onClick = { onFinishOrGiveUpSession(true) },
                            accent = MindfulTokens.EmeraldGreen,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (!state.profile.enforceSession || !isFinite) {
                        MindfulActionButton(
                            text = "Give Up",
                            onClick = { onFinishOrGiveUpSession(false) },
                            filled = false,
                            accent = MindfulTokens.RoseRed,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Text(
                            text = "Strict Mode is active — timer cannot be cancelled early.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            MindfulSectionHeader(title = "Mode & Duration")
            MindfulCard {
                Text(
                    text = "Session Mode",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SessionType.entries.forEach { type ->
                        MindfulChip(
                            label = type.displayLabel(),
                            selected = state.focusMode.sessionType == type,
                            onClick = { onSelectSessionType(type) },
                        )
                    }
                }

                MindfulInsetDivider()

                Text(
                    text = "Timer Length",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val presetsMin = listOf(0, 15, 25, 45, 60, 90, 120)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presetsMin.forEach { mins ->
                        val sec = mins * 60
                        MindfulChip(
                            label = if (mins == 0) "Stopwatch" else DateTimeUtils.minutesToTimeStr(mins),
                            selected = state.profile.sessionDurationSec == sec,
                            onClick = { onSelectDurationSec(sec) },
                        )
                    }
                }
            }

            MindfulSectionHeader(title = "Focus Rules")
            val selectedApps = remember(installedApps, state.profile.distractingApps) {
                val selectedSet = state.profile.distractingApps.toSet()
                installedApps.filter { it.packageName in selectedSet }
                    .distinctBy { it.packageName }
                    .sortedBy { it.name.lowercase() }
            }

            MindfulGroupedBlock {
                MindfulToggleRow(
                    title = "Do Not Disturb",
                    subtitle = "Silence alerts while focusing",
                    checked = state.profile.shouldStartDnd,
                    onCheckedChange = onToggleDnd,
                )
                MindfulInsetDivider()
                MindfulToggleRow(
                    title = "Strict Mode",
                    subtitle = "Lock give-up until timer finishes",
                    checked = state.profile.enforceSession,
                    onCheckedChange = onToggleEnforce,
                )
                MindfulInsetDivider()
                MindfulListRow(
                    title = "Distracting Apps",
                    subtitle = if (selectedApps.isEmpty()) {
                        "Tap to pick apps to block"
                    } else {
                        "${state.profile.distractingApps.size} apps shielded"
                    },
                    trailingText = if (selectedApps.isEmpty()) "Select" else "Edit",
                    showChevron = true,
                    onClick = { showAppPicker = true },
                )
                if (selectedApps.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        selectedApps.forEach { app ->
                            Surface(
                                onClick = { onToggleDistractingApp(app.packageName) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                                        fontWeight = FontWeight.Medium,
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
            }

            MindfulActionButton(
                text = "Start Focus Session",
                onClick = onStartSession,
                icon = Icons.Rounded.PlayArrow,
                enabled = state.profile.distractingApps.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.profile.distractingApps.isEmpty()) {
                Text(
                    text = "Select at least one distracting app above to begin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }

        MindfulSectionHeader(title = "Recent Sessions")
        if (state.recentSessions.isEmpty()) {
            MindfulCard {
                Text(
                    text = "No focus sessions recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val sessions = state.recentSessions.take(15)
            MindfulGroupedBlock {
                sessions.forEachIndexed { index, session ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = session.type.displayLabel(),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            MindfulPillBadge(
                                text = when (session.state) {
                                    SessionState.ACTIVE -> "Active"
                                    SessionState.SUCCESSFUL -> "Completed"
                                    SessionState.FAILED -> "Gave Up"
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
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (session.reflection.isNotBlank()) {
                            Text(
                                text = session.reflection,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    if (index < sessions.lastIndex) {
                        MindfulInsetDivider()
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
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
