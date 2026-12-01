package com.mindful.android.ui.controls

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting
import com.mindful.android.ui.routines.formatMinutesOfDay
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulTokens

@Composable
fun ParentalControlsSection(
    state: ParentalControlsUiState,
    authErrorMessage: String? = null,
    onToggleProtectedAccess: () -> Unit,
    onToggleBlockUninstallInSettings: () -> Unit = {},
    onToggleInvincibleMode: () -> Unit,
    onSetUninstallWindowTime: (Int) -> Unit,
    onSetInvincibleWindowTime: (Int) -> Unit,
    onToggleIncludeAppsTimer: () -> Unit,
    onToggleIncludeAppsLaunchLimit: () -> Unit,
    onToggleIncludeAppsActivePeriod: () -> Unit,
    onToggleIncludeGroupsTimer: () -> Unit,
    onToggleIncludeGroupsActivePeriod: () -> Unit,
    onToggleIncludeShortsTimer: () -> Unit,
    onToggleIncludeBedtimeSchedule: () -> Unit,
    onLockSettingForDays: (HardLockedSetting, Int) -> Unit = { _, _ -> },
    onRequestAdmin: () -> Unit,
    onDisableAdmin: () -> Unit,
) {
    val context = LocalContext.current
    val controls = state.controls
    val isParentalSettingsLocked = HardBlockPolicy.isSettingLocked(
        controls = controls,
        setting = HardLockedSetting.PARENTAL_CONTROLS,
    )
    var selectedLockDays by remember { mutableIntStateOf(7) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Parental Controls & Invincible Mode",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Protected Access", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Require device lock before changing restrictions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = controls.protectedAccess,
                        onCheckedChange = {
                            if (!(controls.protectedAccess && isParentalSettingsLocked)) {
                                onToggleProtectedAccess()
                            }
                        },
                        enabled = !(controls.protectedAccess && isParentalSettingsLocked),
                    )
                }

                authErrorMessage?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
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
                        Text("Tamper Protection (Device Admin)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = when {
                                state.isAdminGranted && !state.canDisableAdmin ->
                                    "Active • Uninstall locked while a Hard Block or Parental lock is active"
                                state.isAdminGranted ->
                                    "Active • Can be disabled anytime when no Hard Block is running"
                                state.hasActiveHardBlock ->
                                    "Inactive • Enable to block uninstall while your Hard Block is active"
                                else ->
                                    "Inactive • Optional unless you want uninstall protection during a Hard Block"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (state.isAdminGranted && state.hasActiveHardBlock) {
                            MindfulPillBadge(
                                text = "UNINSTALL LOCKED • HARD BLOCK ACTIVE",
                                color = MindfulTokens.RoseRed,
                            )
                        }
                    }
                    if (state.isAdminGranted) {
                        OutlinedButton(
                            onClick = onDisableAdmin,
                            enabled = state.canDisableAdmin,
                        ) {
                            Text("Disable")
                        }
                    } else {
                        Button(onClick = onRequestAdmin) {
                            Text("Enable")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Always Block Settings Deactivation", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Active Hard Blocks automatically protect Device Admin and Accessibility in Settings; enable this to keep them locked anytime outside the Uninstall Window.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = controls.blockUninstallInSettings,
                        onCheckedChange = {
                            if (!(controls.blockUninstallInSettings && isParentalSettingsLocked)) {
                                onToggleBlockUninstallInSettings()
                            }
                        },
                        enabled = !(controls.blockUninstallInSettings && isParentalSettingsLocked),
                    )
                }

                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m -> onSetUninstallWindowTime(h * 60 + m) },
                            controls.uninstallWindowTime / 60,
                            controls.uninstallWindowTime % 60,
                            false,
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Uninstall Window (10m): ${formatMinutesOfDay(controls.uninstallWindowTime)}")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Invincible Mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Lock restriction edits outside the daily 10-minute window.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = controls.isInvincibleModeOn,
                        onCheckedChange = {
                            if (!(controls.isInvincibleModeOn && isParentalSettingsLocked)) {
                                onToggleInvincibleMode()
                            }
                        },
                        enabled = !(controls.isInvincibleModeOn && isParentalSettingsLocked),
                    )
                }

                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m -> onSetInvincibleWindowTime(h * 60 + m) },
                            controls.invincibleWindowTime / 60,
                            controls.invincibleWindowTime % 60,
                            false,
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Invincible Window (10m): ${formatMinutesOfDay(controls.invincibleWindowTime)}")
                }
            }
        }

        Text("Included in Invincible Mode", style = MaterialTheme.typography.titleSmall)
        InvincibleToggleRow("App timers", controls.includeAppsTimer, onToggleIncludeAppsTimer)
        InvincibleToggleRow("App launch limits", controls.includeAppsLaunchLimit, onToggleIncludeAppsLaunchLimit)
        InvincibleToggleRow("App active periods", controls.includeAppsActivePeriod, onToggleIncludeAppsActivePeriod)
        InvincibleToggleRow("Group timers", controls.includeGroupsTimer, onToggleIncludeGroupsTimer)
        InvincibleToggleRow("Group active periods", controls.includeGroupsActivePeriod, onToggleIncludeGroupsActivePeriod)
        InvincibleToggleRow("Short-content timer", controls.includeShortsTimer, onToggleIncludeShortsTimer)
        InvincibleToggleRow("Bedtime schedule", controls.includeBedtimeSchedule, onToggleIncludeBedtimeSchedule)

        Text("Selective Setting Hard Locks (Regain Style)", style = MaterialTheme.typography.titleSmall)
        Text(
            text = "Hard-lock specific modules for X days so they cannot be tampered with while keeping all other settings editable.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(1, 3, 7, 14, 30).forEach { days ->
                FilterChip(
                    selected = selectedLockDays == days,
                    onClick = { selectedLockDays = days },
                    label = { Text("${days}d lock") },
                )
            }
        }
        HardLockedSetting.entries.forEach { setting ->
            val untilMs = controls.hardLockedSettings[setting.key] ?: 0L
            val locked = HardBlockPolicy.isActive(untilMs)
            MindfulCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(setting.label, style = MaterialTheme.typography.titleSmall)
                        MindfulPillBadge(
                            text = if (locked) HardBlockPolicy.formatRemaining(untilMs) else "FLEXIBLE",
                            color = if (locked) MindfulTokens.RoseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = { onLockSettingForDays(setting, selectedLockDays) }) {
                        Text(if (locked) "Extend ${selectedLockDays}d" else "Lock ${selectedLockDays}d")
                    }
                }
            }
        }
    }
}

@Composable
private fun InvincibleToggleRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
            )
        }
    }
}
