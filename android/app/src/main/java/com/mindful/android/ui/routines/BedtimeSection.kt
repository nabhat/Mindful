package com.mindful.android.ui.routines

import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.domain.parental.InvincibleLockPolicy
import com.mindful.android.models.AppInfoItem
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Bedtime Routine",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )

        if (isBedtimeLocked) {
            Text(
                text = "Bedtime schedule is locked by Invincible Mode.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Bedtime Schedule", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Duration: ${DateTimeUtils.minutesToTimeStr(state.schedule.scheduleDurationInMins)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.schedule.isScheduleOn,
                    onCheckedChange = onSetScheduleEnabled,
                    enabled = !isBedtimeLocked,
                )
            }
        }

        state.validationHint?.let { hint ->
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onSetStartMinutes(hour * 60 + minute) },
                        state.schedule.scheduleStartTime / 60,
                        state.schedule.scheduleStartTime % 60,
                        false,
                    ).show()
                },
                enabled = !isBedtimeLocked,
                modifier = Modifier.weight(1f),
            ) {
                Text("Start: ${formatMinutesOfDay(state.schedule.scheduleStartTime)}")
            }

            OutlinedButton(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onSetEndMinutes(hour * 60 + minute) },
                        state.schedule.scheduleEndTime / 60,
                        state.schedule.scheduleEndTime % 60,
                        false,
                    ).show()
                },
                enabled = !isBedtimeLocked,
                modifier = Modifier.weight(1f),
            ) {
                Text("End: ${formatMinutesOfDay(state.schedule.scheduleEndTime)}")
            }
        }

        Text("Active Days", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DAY_LABELS.forEachIndexed { index, label ->
                val active = state.schedule.scheduleDays.getOrElse(index) { false }
                FilterChip(
                    selected = active,
                    onClick = { onToggleDay(index) },
                    enabled = !isBedtimeLocked,
                    label = { Text(label) },
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Turn on Do Not Disturb", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = state.schedule.shouldStartDnd,
                    onCheckedChange = onSetShouldStartDnd,
                    enabled = !isBedtimeLocked,
                )
            }
        }

        OutlinedButton(
            onClick = { showAppPicker = true },
            enabled = !isBedtimeLocked,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Distracting Apps (${state.schedule.distractingApps.size} selected)")
        }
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
