package com.mindful.android.ui.dashboard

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.AppUsageEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.InvincibleLockPolicy
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.models.AppUsageMetrics
import com.mindful.android.ui.routines.formatMinutesOfDay
import com.mindful.android.ui.theme.HardBlockConfirmDialog
import com.mindful.android.ui.theme.MindfulActionButton
import com.mindful.android.ui.theme.MindfulAppIcon
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulCircleIconButton
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulLinearBar
import com.mindful.android.ui.theme.MindfulListRow
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulSeekBar
import com.mindful.android.ui.theme.MindfulToggleRow
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.utils.DateTimeUtils
import com.mindful.android.utils.Utils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Per-App Details aligned with Samsung One UI Viewing/Interaction hierarchy and 26dp Focus Blocks.
 */
@Composable
fun AppDetailsScreen(
    app: AppInfoItem,
    todayUsage: AppUsageMetrics,
    launchesToday: Int,
    history: List<AppUsageEntity>,
    restriction: AppRestrictionEntity,
    restrictionGroups: List<RestrictionGroupEntity>,
    parentalControls: ParentalControlsEntity,
    isAdminGranted: Boolean = true,
    onRequestAdmin: () -> Unit = {},
    onBack: () -> Unit,
    onHardBlockDays: (Int) -> Unit = {},
    onSaveLimits: (
        timerSec: Int,
        launchLimit: Int,
        reminderType: ReminderType,
        canAccessInternet: Boolean,
        activePeriodStart: Int,
        activePeriodEnd: Int,
    ) -> Unit,
) {
    val context = LocalContext.current
    val isHardBlocked = HardBlockPolicy.isActive(restriction.hardBlockUntilMs)
    val isTimerLocked = InvincibleLockPolicy.isAppTimerLocked(restriction, parentalControls)
    val isLaunchLimitLocked = InvincibleLockPolicy.isAppLaunchLimitLocked(restriction, parentalControls)
    val isActivePeriodLocked = InvincibleLockPolicy.isAppActivePeriodLocked(restriction, parentalControls)
    var selectedHardBlockDays by remember { mutableIntStateOf(7) }
    var showHardBlockConfirm by remember { mutableStateOf(false) }

    var timerMinutes by remember(restriction) { mutableFloatStateOf((restriction.timerSec / 60).toFloat()) }
    var launchLimit by remember(restriction) { mutableFloatStateOf(restriction.launchLimit.toFloat()) }
    var reminderType by remember(restriction) { mutableStateOf(restriction.reminderType) }
    var canAccessInternet by remember(restriction) { mutableStateOf(restriction.canAccessInternet) }
    var periodEnabled by remember(restriction) { mutableStateOf(restriction.periodDurationInMins > 0) }
    var activeStartMin by remember(restriction) {
        mutableIntStateOf(if (restriction.periodDurationInMins > 0) restriction.activePeriodStart else 9 * 60)
    }
    var activeEndMin by remember(restriction) {
        mutableIntStateOf(if (restriction.periodDurationInMins > 0) restriction.activePeriodEnd else 21 * 60)
    }
    var savedBanner by remember { mutableStateOf(false) }

    val groupName = remember(restriction.associatedGroupId, restrictionGroups) {
        restriction.associatedGroupId?.let { id ->
            restrictionGroups.firstOrNull { it.id == id }?.groupName
        }
    }
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // --- One UI Viewing Header ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MindfulCircleIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
            )
            MindfulAppIcon(
                iconBytes = app.iconBytes,
                contentDescription = app.name,
                size = 46.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (app.isImpSysApp) {
            MindfulPillBadge(
                text = "System app — limits read-only for safety",
                color = MindfulTokens.RoseRed,
            )
        }

        MindfulGroupedBlock {
            MindfulListRow(
                title = "Today's Screen Time",
                trailingText = DateTimeUtils.secondsToTimeStr(todayUsage.screenTimeSec),
            )
            MindfulInsetDivider()
            MindfulListRow(
                title = "Launches Today",
                trailingText = "$launchesToday",
            )
            MindfulInsetDivider()
            MindfulListRow(
                title = "Network Data",
                subtitle = "Mobile ${Utils.formatDataMBs(todayUsage.mobileDataKb / 1024)} • Wi-Fi ${Utils.formatDataMBs(todayUsage.wifiDataKb / 1024)}",
                trailingText = Utils.formatDataMBs(todayUsage.totalDataKb / 1024),
            )
            if (groupName != null) {
                MindfulInsetDivider()
                MindfulListRow(
                    title = "Restriction Group",
                    trailingText = groupName,
                )
            }
        }

        // --- Outright X-Day App Blocker ---
        MindfulSectionHeader(
            title = "Outright App Blocker",
            badge = if (isHardBlocked) HardBlockPolicy.formatRemaining(restriction.hardBlockUntilMs) else "Flexible",
            badgeColor = if (isHardBlocked) MindfulTokens.RoseRed else MaterialTheme.colorScheme.primary,
        )
        MindfulCard(
            borderColor = if (isHardBlocked) MindfulTokens.RoseRed.copy(alpha = 0.4f) else null,
        ) {
            Text(
                text = if (isHardBlocked) {
                    "Outright blocked until ${SimpleDateFormat("EEE, MMM d HH:mm", Locale.getDefault()).format(Date(restriction.hardBlockUntilMs))}. Unrelated apps stay editable; Device Admin locks uninstall while active."
                } else {
                    "Block opening this app outright for X days. Active hard blocks cannot be shortened early and lock uninstall when Device Admin is active."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(1, 3, 7, 14, 30).forEach { days ->
                    MindfulChip(
                        label = "${days}d",
                        selected = selectedHardBlockDays == days,
                        onClick = { selectedHardBlockDays = days },
                        accent = MindfulTokens.RoseRed,
                        enabled = !app.isImpSysApp,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MindfulChip(
                    label = "-",
                    selected = false,
                    onClick = { if (selectedHardBlockDays > 1) selectedHardBlockDays-- },
                    enabled = !app.isImpSysApp && selectedHardBlockDays > 1,
                )
                Text(
                    text = "$selectedHardBlockDays day(s)",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    fontWeight = FontWeight.SemiBold,
                )
                MindfulChip(
                    label = "+",
                    selected = false,
                    onClick = { selectedHardBlockDays++ },
                    enabled = !app.isImpSysApp,
                )
                Spacer(modifier = Modifier.weight(1f))
                MindfulActionButton(
                    text = if (isHardBlocked) "Extend Block" else "Block ${selectedHardBlockDays}d",
                    onClick = { showHardBlockConfirm = true },
                    icon = Icons.Rounded.Lock,
                    accent = MindfulTokens.RoseRed,
                    enabled = !app.isImpSysApp,
                )
            }
        }

        // --- App Limits ---
        MindfulSectionHeader(title = "Daily Limits & Window")
        MindfulCard {
            if (isTimerLocked || isLaunchLimitLocked || isActivePeriodLocked) {
                MindfulPillBadge(
                    text = "Active limits locked by Invincible Mode",
                    color = MindfulTokens.RoseRed,
                )
            }

            Text(
                text = if (timerMinutes.roundToInt() == 0) {
                    "Daily timer: Off"
                } else {
                    "Daily timer: ${DateTimeUtils.minutesToTimeStr(timerMinutes.roundToInt())}"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            MindfulSeekBar(
                value = timerMinutes,
                onValueChange = {
                    if (!isTimerLocked && !app.isImpSysApp) {
                        timerMinutes = it
                        savedBanner = false
                    }
                },
                enabled = !isTimerLocked && !app.isImpSysApp,
                valueRange = 0f..180f,
                steps = 35,
            )

            Text(
                text = if (launchLimit.roundToInt() == 0) {
                    "Launch limit: Off"
                } else {
                    "Launch limit: ${launchLimit.roundToInt()} / day"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            MindfulSeekBar(
                value = launchLimit,
                onValueChange = {
                    if (!isLaunchLimitLocked && !app.isImpSysApp) {
                        launchLimit = it
                        savedBanner = false
                    }
                },
                enabled = !isLaunchLimitLocked && !app.isImpSysApp,
                valueRange = 0f..50f,
                steps = 49,
            )

            MindfulInsetDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active Period Window",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = if (periodEnabled) {
                            "${formatMinutesOfDay(activeStartMin)} – ${formatMinutesOfDay(activeEndMin)}"
                        } else {
                            "Allowed all day"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            MindfulToggleRow(
                title = "Enforce Window",
                checked = periodEnabled,
                enabled = !isActivePeriodLocked && !app.isImpSysApp,
                onCheckedChange = { enabled ->
                    periodEnabled = enabled
                    savedBanner = false
                },
            )

            if (periodEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MindfulActionButton(
                        text = "Start ${formatMinutesOfDay(activeStartMin)}",
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    activeStartMin = h * 60 + m
                                    savedBanner = false
                                },
                                activeStartMin / 60,
                                activeStartMin % 60,
                                false,
                            ).show()
                        },
                        filled = false,
                        enabled = !isActivePeriodLocked && !app.isImpSysApp,
                        modifier = Modifier.weight(1f),
                    )
                    MindfulActionButton(
                        text = "End ${formatMinutesOfDay(activeEndMin)}",
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    activeEndMin = h * 60 + m
                                    savedBanner = false
                                },
                                activeEndMin / 60,
                                activeEndMin % 60,
                                false,
                            ).show()
                        },
                        filled = false,
                        enabled = !isActivePeriodLocked && !app.isImpSysApp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            MindfulInsetDivider()

            Text(
                text = "Reminder Style",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReminderType.entries.forEach { option ->
                    MindfulChip(
                        label = option.name.lowercase().replace('_', ' '),
                        selected = reminderType == option,
                        onClick = {
                            reminderType = option
                            savedBanner = false
                        },
                        enabled = !app.isImpSysApp,
                    )
                }
            }

            MindfulToggleRow(
                title = "Allow Internet Access",
                checked = canAccessInternet,
                enabled = !app.isImpSysApp,
                onCheckedChange = {
                    canAccessInternet = it
                    savedBanner = false
                },
            )

            if (savedBanner) {
                MindfulPillBadge(
                    text = "Restrictions saved",
                    color = MindfulTokens.EmeraldGreen,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MindfulActionButton(
                    text = "Reset Unlocked",
                    onClick = {
                        if (!isTimerLocked) timerMinutes = 0f
                        if (!isLaunchLimitLocked) launchLimit = 0f
                        if (!isActivePeriodLocked) periodEnabled = false
                        canAccessInternet = true
                        savedBanner = false
                    },
                    filled = false,
                    enabled = !app.isImpSysApp,
                    modifier = Modifier.weight(1f),
                )
                MindfulActionButton(
                    text = "Save Changes",
                    onClick = {
                        val start = if (periodEnabled) activeStartMin else 0
                        val end = if (periodEnabled) activeEndMin else 0
                        onSaveLimits(
                            timerMinutes.roundToInt() * 60,
                            launchLimit.roundToInt(),
                            reminderType,
                            canAccessInternet,
                            start,
                            end,
                        )
                        savedBanner = true
                    },
                    enabled = !app.isImpSysApp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        MindfulSectionHeader(title = "7-Day Usage History")
        MindfulCard {
            if (history.isEmpty()) {
                Text(
                    text = "Daily historical records will appear after midnight syncs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val maxDaySec = history.maxOfOrNull { it.screenTimeSec }?.coerceAtLeast(1) ?: 1
                history.reversed().forEach { day ->
                    val totalDataMb = (day.mobileDataKb + day.wifiDataKb) / 1024
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = dateFormat.format(Date(day.dateMs)),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "${DateTimeUtils.secondsToTimeStr(day.screenTimeSec)} • ${Utils.formatDataMBs(totalDataMb)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        MindfulLinearBar(
                            progress = day.screenTimeSec.toFloat() / maxDaySec.toFloat(),
                            height = 4.dp,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }

    if (showHardBlockConfirm) {
        HardBlockConfirmDialog(
            targetLabel = app.name,
            days = selectedHardBlockDays,
            isAdminGranted = isAdminGranted,
            onRequestAdmin = onRequestAdmin,
            onConfirm = {
                showHardBlockConfirm = false
                onHardBlockDays(selectedHardBlockDays)
            },
            onDismiss = { showHardBlockConfirm = false },
        )
    }
}
