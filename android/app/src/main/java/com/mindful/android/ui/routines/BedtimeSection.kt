package com.mindful.android.ui.routines

import android.app.TimePickerDialog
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.domain.parental.InvincibleLockPolicy
import com.mindful.android.models.AppInfoItem
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulListRow
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulToggleRow
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.ui.theme.MindfulViewingHeader
import com.mindful.android.utils.DateTimeUtils

private val DAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun BedtimeSection(
    state: BedtimeUiState,
    installedApps: List<AppInfoItem>,
    parentalControls: ParentalControlsEntity = ParentalControlsEntity(),
    onSetStartMinutes: (Int) -> Unit,
    onSetEndMinutes: (Int) -> Unit,
    onToggleDay: (Int) -> Unit,
    onSetShouldStartDnd: (Boolean) -> Unit,
    onToggleDistractingApp: (String) -> Unit,
    onSetScheduleEnabled: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var showAppPicker by remember { mutableStateOf(false) }
    val isBedtimeLocked = InvincibleLockPolicy.isBedtimeLocked(state.schedule, parentalControls)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MindfulViewingHeader(
            title = "${formatMinutesOfDay(state.schedule.scheduleStartTime)} – ${formatMinutesOfDay(state.schedule.scheduleEndTime)}",
            subtitle = "Wind-down window • ${DateTimeUtils.minutesToTimeStr(state.schedule.scheduleDurationInMins)}",
            badge = if (state.schedule.isScheduleOn) "Bedtime Active" else "Bedtime Off",
            badgeColor = if (state.schedule.isScheduleOn) MindfulTokens.EmeraldGreen else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (isBedtimeLocked) {
            MindfulPillBadge(
                text = "Bedtime locked by Invincible Mode",
                color = MindfulTokens.RoseRed,
            )
        }

        state.validationHint?.let { hint ->
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }

        MindfulSectionHeader(title = "Schedule")
        MindfulGroupedBlock {
            MindfulToggleRow(
                title = "Enable Bedtime Schedule",
                subtitle = DateTimeUtils.minutesToTimeStr(state.schedule.scheduleDurationInMins),
                checked = state.schedule.isScheduleOn,
                enabled = !isBedtimeLocked,
                onCheckedChange = onSetScheduleEnabled,
            )
            MindfulInsetDivider()
            MindfulListRow(
                title = "Start Time",
                trailingText = formatMinutesOfDay(state.schedule.scheduleStartTime),
                showChevron = !isBedtimeLocked,
                onClick = if (!isBedtimeLocked) {
                    {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> onSetStartMinutes(hour * 60 + minute) },
                            state.schedule.scheduleStartTime / 60,
                            state.schedule.scheduleStartTime % 60,
                            false,
                        ).show()
                    }
                } else {
                    null
                },
            )
            MindfulInsetDivider()
            MindfulListRow(
                title = "Wake Up Time",
                trailingText = formatMinutesOfDay(state.schedule.scheduleEndTime),
                showChevron = !isBedtimeLocked,
                onClick = if (!isBedtimeLocked) {
                    {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> onSetEndMinutes(hour * 60 + minute) },
                            state.schedule.scheduleEndTime / 60,
                            state.schedule.scheduleEndTime % 60,
                            false,
                        ).show()
                    }
                } else {
                    null
                },
            )
        }

        MindfulSectionHeader(title = "Active Days")
        MindfulCard {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DAY_LABELS.forEachIndexed { index, label ->
                    val active = state.schedule.scheduleDays.getOrElse(index) { false }
                    MindfulChip(
                        label = label,
                        selected = active,
                        enabled = !isBedtimeLocked,
                        onClick = { onToggleDay(index) },
                    )
                }
            }
        }

        MindfulSectionHeader(title = "Wind-Down Behavior")
        MindfulGroupedBlock {
            MindfulToggleRow(
                title = "Turn on Do Not Disturb",
                checked = state.schedule.shouldStartDnd,
                enabled = !isBedtimeLocked,
                onCheckedChange = onSetShouldStartDnd,
            )
            MindfulInsetDivider()
            MindfulListRow(
                title = "Distracting Apps",
                subtitle = "${state.schedule.distractingApps.size} apps blocked during bedtime",
                trailingText = "Select",
                showChevron = !isBedtimeLocked,
                onClick = if (!isBedtimeLocked) {
                    { showAppPicker = true }
                } else {
                    null
                },
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    if (showAppPicker) {
        AppChecklistDialog(
            title = "Bedtime Distracting Apps",
            apps = installedApps,
            selectedPackages = state.schedule.distractingApps.toSet(),
            onToggleApp = onToggleDistractingApp,
            onDismiss = { showAppPicker = false },
        )
    }
}
