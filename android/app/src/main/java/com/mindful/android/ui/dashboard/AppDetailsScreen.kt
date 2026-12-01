package com.mindful.android.ui.dashboard

import android.app.TimePickerDialog
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.utils.DateTimeUtils
import com.mindful.android.utils.Utils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-screen Per-App Dashboard showing usage metrics, 7-day history, associated restriction group,
 * and editable per-app restrictions with Invincible Mode lock enforcement.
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

    val iconBitmap = remember(app.packageName, app.iconBytes) {
        app.iconBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onBack) {
                Text("Back")
            }
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.name,
                    modifier = Modifier.size(40.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (app.isImpSysApp) {
            Text(
                text = "Critical system app — limits are read-only for safety.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Today's Activity", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Screen: ${DateTimeUtils.secondsToTimeStr(todayUsage.screenTimeSec)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Launches: $launchesToday",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Mobile: ${Utils.formatDataMBs(todayUsage.mobileDataKb / 1024)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Wi-Fi: ${Utils.formatDataMBs(todayUsage.wifiDataKb / 1024)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (groupName != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Restriction Group", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = groupName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        MindfulCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Outright App Blocker", style = MaterialTheme.typography.titleMedium)
                    MindfulPillBadge(
                        text = if (isHardBlocked) {
                            HardBlockPolicy.formatRemaining(restriction.hardBlockUntilMs)
                        } else {
                            "FLEXIBLE"
                        },
                        color = if (isHardBlocked) MindfulTokens.RoseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = if (isHardBlocked) {
                        "Outright blocked until ${SimpleDateFormat("EEE, MMM d HH:mm", Locale.getDefault()).format(Date(restriction.hardBlockUntilMs))}. Unrelated apps & settings stay editable, and Device Admin locks uninstall while active."
                    } else {
                        "Immediately block opening this app for X days. Active hard blocks cannot be shortened early and lock uninstall if Device Admin is granted; unrelated apps & settings stay editable."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(1, 3, 7, 14, 30).forEach { days ->
                        FilterChip(
                            selected = selectedHardBlockDays == days,
                            onClick = { selectedHardBlockDays = days },
                            label = { Text("${days}d") },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { if (selectedHardBlockDays > 1) selectedHardBlockDays-- },
                        enabled = !app.isImpSysApp && selectedHardBlockDays > 1,
                    ) {
                        Text("-")
                    }
                    Text(
                        text = "$selectedHardBlockDays day(s)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedButton(
                        onClick = { selectedHardBlockDays++ },
                        enabled = !app.isImpSysApp,
                    ) {
                        Text("+")
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = { showHardBlockConfirm = true },
                        enabled = !app.isImpSysApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MindfulTokens.RoseRed,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(if (isHardBlocked) "Extend Block" else "Block ${selectedHardBlockDays}d")
                    }
                }
            }
        }

        MindfulCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Restrictions", style = MaterialTheme.typography.titleMedium)

                if (isTimerLocked || isLaunchLimitLocked || isActivePeriodLocked) {
                    Text(
                        text = "Active limits are locked by Invincible Mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Text(
                    text = if (timerMinutes.roundToInt() == 0) {
                        "Daily timer: Off"
                    } else {
                        "Daily timer: ${DateTimeUtils.minutesToTimeStr(timerMinutes.roundToInt())}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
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
                )
                Slider(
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active Period Window", style = MaterialTheme.typography.bodyMedium)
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
                    Switch(
                        checked = periodEnabled,
                        onCheckedChange = { enabled ->
                            periodEnabled = enabled
                            savedBanner = false
                        },
                        enabled = !isActivePeriodLocked && !app.isImpSysApp,
                    )
                }

                if (periodEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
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
                            enabled = !isActivePeriodLocked && !app.isImpSysApp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Start ${formatMinutesOfDay(activeStartMin)}")
                        }
                        OutlinedButton(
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
                            enabled = !isActivePeriodLocked && !app.isImpSysApp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("End ${formatMinutesOfDay(activeEndMin)}")
                        }
                    }
                }

                Text("Reminder style", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReminderType.entries.forEach { option ->
                        FilterChip(
                            selected = reminderType == option,
                            onClick = {
                                reminderType = option
                                savedBanner = false
                            },
                            enabled = !app.isImpSysApp,
                            label = { Text(option.name.lowercase().replace('_', ' ')) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Allow internet access", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = canAccessInternet,
                        onCheckedChange = {
                            canAccessInternet = it
                            savedBanner = false
                        },
                        enabled = !app.isImpSysApp,
                    )
                }

                if (savedBanner) {
                    Text(
                        text = "Restrictions saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        onClick = {
                            if (!isTimerLocked) timerMinutes = 0f
                            if (!isLaunchLimitLocked) launchLimit = 0f
                            if (!isActivePeriodLocked) periodEnabled = false
                            canAccessInternet = true
                            savedBanner = false
                        },
                        enabled = !app.isImpSysApp,
                    ) {
                        Text("Reset Unlocked")
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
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
                    ) {
                        Text("Save Changes")
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("7-Day Usage History", style = MaterialTheme.typography.titleMedium)
                if (history.isEmpty()) {
                    Text(
                        text = "Daily historical records will appear after midnight syncs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    history.reversed().forEach { day ->
                        val totalDataMb = (day.mobileDataKb + day.wifiDataKb) / 1024
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = dateFormat.format(Date(day.dateMs)),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "${DateTimeUtils.secondsToTimeStr(day.screenTimeSec)} • ${Utils.formatDataMBs(totalDataMb)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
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
