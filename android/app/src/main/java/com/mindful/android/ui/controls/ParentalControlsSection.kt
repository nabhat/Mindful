package com.mindful.android.ui.controls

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.mindful.android.ui.theme.HardBlockConfirmDialog
import com.mindful.android.ui.theme.MindfulActionButton
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulListRow
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulToggleRow
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.ui.theme.MindfulViewingHeader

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
    var pendingSettingLock by remember { mutableStateOf<HardLockedSetting?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MindfulSectionHeader(
            title = "Access & Tamper Protection",
            badge = when {
                state.hasActiveHardBlock && state.isAdminGranted -> "Uninstall Locked"
                controls.isInvincibleModeOn -> "Invincible Active"
                controls.protectedAccess -> "Biometric Lock On"
                else -> "Standard Access"
            },
            badgeColor = when {
                state.hasActiveHardBlock && state.isAdminGranted -> MindfulTokens.RoseRed
                controls.isInvincibleModeOn || controls.protectedAccess -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        MindfulGroupedBlock {
            MindfulToggleRow(
                title = "Protected Access",
                subtitle = "Require biometric / device lock on launch",
                checked = controls.protectedAccess,
                enabled = !(controls.protectedAccess && isParentalSettingsLocked),
                onCheckedChange = {
                    if (!(controls.protectedAccess && isParentalSettingsLocked)) {
                        onToggleProtectedAccess()
                    }
                },
            )

            authErrorMessage?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                )
            }

            MindfulInsetDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Device Admin Protection",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = when {
                            state.isAdminGranted && !state.canDisableAdmin ->
                                "Locked while a Hard Block or Parental lock runs"
                            state.isAdminGranted ->
                                "Active • Can disable while no Hard Block runs"
                            state.hasActiveHardBlock ->
                                "Inactive • Enable to block uninstall during Hard Block"
                            else ->
                                "Optional until you commit a Hard Block"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.isAdminGranted) {
                    MindfulChip(
                        label = if (state.canDisableAdmin) "Disable" else "Locked",
                        selected = !state.canDisableAdmin,
                        accent = if (state.canDisableAdmin) MaterialTheme.colorScheme.primary else MindfulTokens.RoseRed,
                        enabled = state.canDisableAdmin,
                        onClick = onDisableAdmin,
                    )
                } else {
                    MindfulChip(
                        label = "Enable",
                        selected = true,
                        onClick = onRequestAdmin,
                    )
                }
            }

            MindfulInsetDivider()

            MindfulToggleRow(
                title = "Always Lock Settings Deactivation",
                subtitle = "Active Hard Blocks protect Settings automatically; enable to also guard outside Hard Blocks.",
                checked = controls.blockUninstallInSettings,
                enabled = !(controls.blockUninstallInSettings && isParentalSettingsLocked),
                onCheckedChange = {
                    if (!(controls.blockUninstallInSettings && isParentalSettingsLocked)) {
                        onToggleBlockUninstallInSettings()
                    }
                },
            )

            MindfulInsetDivider()

            MindfulListRow(
                title = "Uninstall Window (10m)",
                subtitle = "Daily window allowing manual deactivation",
                trailingText = formatMinutesOfDay(controls.uninstallWindowTime),
                showChevron = true,
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, h, m -> onSetUninstallWindowTime(h * 60 + m) },
                        controls.uninstallWindowTime / 60,
                        controls.uninstallWindowTime % 60,
                        false,
                    ).show()
                },
            )
        }

        MindfulSectionHeader(title = "Invincible Mode")
        MindfulGroupedBlock {
            MindfulToggleRow(
                title = "Invincible Mode",
                subtitle = "Lock restriction edits outside daily 10m window",
                checked = controls.isInvincibleModeOn,
                enabled = !(controls.isInvincibleModeOn && isParentalSettingsLocked),
                onCheckedChange = {
                    if (!(controls.isInvincibleModeOn && isParentalSettingsLocked)) {
                        onToggleInvincibleMode()
                    }
                },
            )
            MindfulInsetDivider()
            MindfulListRow(
                title = "Invincible Window (10m)",
                subtitle = "Daily window when locked limits become editable",
                trailingText = formatMinutesOfDay(controls.invincibleWindowTime),
                showChevron = true,
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, h, m -> onSetInvincibleWindowTime(h * 60 + m) },
                        controls.invincibleWindowTime / 60,
                        controls.invincibleWindowTime % 60,
                        false,
                    ).show()
                },
            )
        }

        MindfulSectionHeader(title = "Included in Invincible Mode")
        MindfulGroupedBlock {
            val rules = listOf(
                Triple("App timers", controls.includeAppsTimer, onToggleIncludeAppsTimer),
                Triple("App launch limits", controls.includeAppsLaunchLimit, onToggleIncludeAppsLaunchLimit),
                Triple("App active periods", controls.includeAppsActivePeriod, onToggleIncludeAppsActivePeriod),
                Triple("Group timers", controls.includeGroupsTimer, onToggleIncludeGroupsTimer),
                Triple("Group active periods", controls.includeGroupsActivePeriod, onToggleIncludeGroupsActivePeriod),
                Triple("Short-content timer", controls.includeShortsTimer, onToggleIncludeShortsTimer),
                Triple("Bedtime schedule", controls.includeBedtimeSchedule, onToggleIncludeBedtimeSchedule),
            )
            rules.forEachIndexed { index, (label, checked, onToggle) ->
                MindfulToggleRow(
                    title = label,
                    checked = checked,
                    onCheckedChange = { onToggle() },
                )
                if (index < rules.lastIndex) {
                    MindfulInsetDivider()
                }
            }
        }

        MindfulSectionHeader(title = "Selective Setting Hard Locks")
        Text(
            text = "Lock chosen modules for X days without restricting unrelated settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(1, 3, 7, 14, 30).forEach { days ->
                MindfulChip(
                    label = "${days}d lock",
                    selected = selectedLockDays == days,
                    onClick = { selectedLockDays = days },
                    accent = MindfulTokens.RoseRed,
                )
            }
        }
        MindfulGroupedBlock {
            HardLockedSetting.entries.forEachIndexed { index, setting ->
                val untilMs = controls.hardLockedSettings[setting.key] ?: 0L
                val locked = HardBlockPolicy.isActive(untilMs)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = setting.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        MindfulPillBadge(
                            text = if (locked) HardBlockPolicy.formatRemaining(untilMs) else "Flexible",
                            color = if (locked) MindfulTokens.RoseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    MindfulChip(
                        label = if (locked) "Extend ${selectedLockDays}d" else "Lock ${selectedLockDays}d",
                        selected = locked,
                        accent = MindfulTokens.RoseRed,
                        onClick = { pendingSettingLock = setting },
                    )
                }
                if (index < HardLockedSetting.entries.lastIndex) {
                    MindfulInsetDivider()
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    pendingSettingLock?.let { setting ->
        HardBlockConfirmDialog(
            targetLabel = setting.label,
            days = selectedLockDays,
            isAdminGranted = state.isAdminGranted,
            onRequestAdmin = onRequestAdmin,
            onConfirm = {
                onLockSettingForDays(setting, selectedLockDays)
                pendingSettingLock = null
            },
            onDismiss = { pendingSettingLock = null },
        )
    }
}
