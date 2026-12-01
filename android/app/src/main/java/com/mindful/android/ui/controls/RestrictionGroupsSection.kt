package com.mindful.android.ui.controls

import android.app.TimePickerDialog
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.domain.parental.InvincibleLockPolicy
import com.mindful.android.models.AppInfoItem
import com.mindful.android.ui.routines.AppChecklistDialog
import com.mindful.android.ui.routines.formatMinutesOfDay
import com.mindful.android.utils.DateTimeUtils
import kotlin.math.roundToInt

@Composable
fun RestrictionGroupsSection(
    state: RestrictionGroupsUiState,
    installedApps: List<AppInfoItem>,
    parentalControls: ParentalControlsEntity = ParentalControlsEntity(),
    onCreateGroup: (
        groupName: String,
        timerSec: Int,
        activePeriodStart: Int,
        activePeriodEnd: Int,
        distractingApps: List<String>,
    ) -> Unit,
    onUpdateGroup: (RestrictionGroupEntity) -> Unit,
    onDeleteGroup: (Int) -> Unit,
) {
    var editingGroup by remember { mutableStateOf<RestrictionGroupEntity?>(null) }
    var isCreating by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Restriction Groups",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Button(onClick = { isCreating = true }) {
                Text("New Group")
            }
        }

        if (state.groups.isEmpty()) {
            Text(
                text = "Group multiple apps under a shared daily timer and active period.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            state.groups.forEach { group ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = group.groupName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            val isDeleteLocked = InvincibleLockPolicy.isGroupTimerLocked(group, parentalControls) ||
                                InvincibleLockPolicy.isGroupActivePeriodLocked(group, parentalControls)
                            Row {
                                TextButton(onClick = { editingGroup = group }) {
                                    Text("Edit")
                                }
                                TextButton(
                                    onClick = { onDeleteGroup(group.id) },
                                    enabled = !isDeleteLocked,
                                ) {
                                    Text("Delete")
                                }
                            }
                        }

                        val details = buildList {
                            if (group.timerSec > 0) {
                                add("Timer: ${DateTimeUtils.minutesToTimeStr(group.timerSec / 60)}")
                            }
                            if (group.periodDurationInMins > 0) {
                                add(
                                    "Active: ${formatMinutesOfDay(group.activePeriodStart)} – " +
                                        formatMinutesOfDay(group.activePeriodEnd)
                                )
                            }
                            add("${group.distractingApps.size} apps")
                        }.joinToString(" • ")

                        Text(
                            text = details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (isCreating) {
        GroupEditorDialog(
            initial = RestrictionGroupEntity(),
            installedApps = installedApps,
            isTimerLocked = false,
            isActivePeriodLocked = false,
            onDismiss = { isCreating = false },
            onSave = { draft ->
                onCreateGroup(
                    draft.groupName,
                    draft.timerSec,
                    draft.activePeriodStart,
                    draft.activePeriodEnd,
                    draft.distractingApps,
                )
                isCreating = false
            },
        )
    }

    editingGroup?.let { current ->
        GroupEditorDialog(
            initial = current,
            installedApps = installedApps,
            isTimerLocked = InvincibleLockPolicy.isGroupTimerLocked(current, parentalControls),
            isActivePeriodLocked = InvincibleLockPolicy.isGroupActivePeriodLocked(current, parentalControls),
            onDismiss = { editingGroup = null },
            onSave = { updated ->
                onUpdateGroup(updated)
                editingGroup = null
            },
        )
    }
}

@Composable
private fun GroupEditorDialog(
    initial: RestrictionGroupEntity,
    installedApps: List<AppInfoItem>,
    isTimerLocked: Boolean,
    isActivePeriodLocked: Boolean,
    onDismiss: () -> Unit,
    onSave: (RestrictionGroupEntity) -> Unit,
) {
    val context = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial.groupName) }
    var timerMinutes by remember(initial) { mutableFloatStateOf((initial.timerSec / 60).toFloat()) }
    var startMin by remember(initial) { mutableIntStateOf(initial.activePeriodStart) }
    var endMin by remember(initial) { mutableIntStateOf(initial.activePeriodEnd) }
    var selectedApps by remember(initial) { mutableStateOf(initial.distractingApps.toSet()) }
    var showAppsPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0) "Create Group" else "Edit Group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isTimerLocked || isActivePeriodLocked) {
                    Text(
                        text = "Locked by Invincible Mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = if (timerMinutes.roundToInt() == 0) {
                        "Shared timer: Off"
                    } else {
                        "Shared timer: ${DateTimeUtils.minutesToTimeStr(timerMinutes.roundToInt())}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = timerMinutes,
                    onValueChange = { if (!isTimerLocked) timerMinutes = it },
                    enabled = !isTimerLocked,
                    valueRange = 0f..240f,
                    steps = 47,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m -> startMin = h * 60 + m },
                                startMin / 60,
                                startMin % 60,
                                false,
                            ).show()
                        },
                        enabled = !isActivePeriodLocked,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Start ${formatMinutesOfDay(startMin)}")
                    }
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m -> endMin = h * 60 + m },
                                endMin / 60,
                                endMin % 60,
                                false,
                            ).show()
                        },
                        enabled = !isActivePeriodLocked,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("End ${formatMinutesOfDay(endMin)}")
                    }
                }

                OutlinedButton(
                    onClick = { showAppsPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Select Apps (${selectedApps.size} selected)")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            groupName = name.trim(),
                            timerSec = timerMinutes.roundToInt() * 60,
                            activePeriodStart = startMin,
                            activePeriodEnd = endMin,
                            distractingApps = selectedApps.toList(),
                        )
                    )
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )

    if (showAppsPicker) {
        AppChecklistDialog(
            title = "Group Apps",
            apps = installedApps,
            selectedPackages = selectedApps,
            onToggleApp = { pkg ->
                selectedApps = if (pkg in selectedApps) selectedApps - pkg else selectedApps + pkg
            },
            onDismiss = { showAppsPicker = false },
        )
    }
}
