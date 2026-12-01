package com.mindful.android.ui.dashboard

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.domain.parental.InvincibleLockPolicy
import com.mindful.android.domain.usage.UsageSortType
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.models.AppUsageMetrics
import com.mindful.android.utils.DateTimeUtils
import com.mindful.android.utils.Utils
import kotlin.math.roundToInt

@Composable
fun AppsUsageTab(
    state: DashboardUiState,
    parentalControls: ParentalControlsEntity = ParentalControlsEntity(),
    onSearchQueryChange: (String) -> Unit,
    onSortTypeChange: (UsageSortType) -> Unit,
    onToggleIncludeUnused: () -> Unit,
    onSaveAppLimits: (
        appPackage: String,
        timerSec: Int,
        launchLimit: Int,
        reminderType: ReminderType,
        canAccessInternet: Boolean,
    ) -> Unit,
) {
    var editingApp by remember { mutableStateOf<AppInfoItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchQueryChange,
            label = { Text("Search installed apps") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.sortType == UsageSortType.SCREEN_USAGE,
                onClick = { onSortTypeChange(UsageSortType.SCREEN_USAGE) },
                label = { Text("Screen Time") },
            )
            FilterChip(
                selected = state.sortType == UsageSortType.NETWORK_USAGE,
                onClick = { onSortTypeChange(UsageSortType.NETWORK_USAGE) },
                label = { Text("Network") },
            )
            FilterChip(
                selected = state.sortType == UsageSortType.ALPHABETIC,
                onClick = { onSortTypeChange(UsageSortType.ALPHABETIC) },
                label = { Text("A-Z") },
            )
            FilterChip(
                selected = state.includeUnused,
                onClick = onToggleIncludeUnused,
                label = { Text("Include unused") },
            )
        }

        if (state.filteredApps.isEmpty() && !state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No matching apps found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.filteredApps, key = { it.packageName }) { app ->
                    val usage = state.usagesByPackage[app.packageName] ?: AppUsageMetrics()
                    val restriction = state.restrictions[app.packageName]
                    val launches = state.launchCounts[app.packageName] ?: 0
                    AppUsageRow(
                        app = app,
                        usage = usage,
                        launches = launches,
                        restriction = restriction,
                        onClick = { editingApp = app },
                    )
                }
            }
        }
    }

    editingApp?.let { targetApp ->
        val existing = state.restrictions[targetApp.packageName]
            ?: AppRestrictionEntity(appPackage = targetApp.packageName)
        AppLimitEditorDialog(
            app = targetApp,
            existing = existing,
            isTimerLocked = InvincibleLockPolicy.isAppTimerLocked(existing, parentalControls),
            isLaunchLimitLocked = InvincibleLockPolicy.isAppLaunchLimitLocked(existing, parentalControls),
            onDismiss = { editingApp = null },
            onSave = { timerSec, launchLimit, reminderType, canAccessInternet ->
                onSaveAppLimits(
                    targetApp.packageName,
                    timerSec,
                    launchLimit,
                    reminderType,
                    canAccessInternet,
                )
                editingApp = null
            },
        )
    }
}

@Composable
private fun AppUsageRow(
    app: AppInfoItem,
    usage: AppUsageMetrics,
    launches: Int,
    restriction: AppRestrictionEntity?,
    onClick: () -> Unit,
) {
    val iconBitmap = remember(app.packageName, app.iconBytes) {
        app.iconBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
                .getOrNull()
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.name,
                    modifier = Modifier.size(40.dp),
                )
            } else {
                Spacer(modifier = Modifier.size(40.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = buildString {
                        append(DateTimeUtils.secondsToTimeStr(usage.screenTimeSec))
                        append(" • ")
                        append(Utils.formatDataMBs(usage.totalDataKb / 1024))
                        if (launches > 0) append(" • $launches launches")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (restriction != null && (restriction.timerSec > 0 || restriction.launchLimit > 0 || !restriction.canAccessInternet)) {
                    Text(
                        text = buildList {
                            if (restriction.timerSec > 0) {
                                add("Timer ${DateTimeUtils.minutesToTimeStr(restriction.timerSec / 60)}")
                            }
                            if (restriction.launchLimit > 0) {
                                add("Max ${restriction.launchLimit} launches")
                            }
                            if (!restriction.canAccessInternet) {
                                add("Internet blocked")
                            }
                        }.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppLimitEditorDialog(
    app: AppInfoItem,
    existing: AppRestrictionEntity,
    isTimerLocked: Boolean,
    isLaunchLimitLocked: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        timerSec: Int,
        launchLimit: Int,
        reminderType: ReminderType,
        canAccessInternet: Boolean,
    ) -> Unit,
) {
    var timerMinutes by remember(existing) { mutableFloatStateOf((existing.timerSec / 60).toFloat()) }
    var launchLimit by remember(existing) { mutableFloatStateOf(existing.launchLimit.toFloat()) }
    var reminderType by remember(existing) { mutableStateOf(existing.reminderType) }
    var canAccessInternet by remember(existing) { mutableStateOf(existing.canAccessInternet) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isTimerLocked || isLaunchLimitLocked) {
                    Text(
                        text = "Locked by Invincible Mode",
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
                    onValueChange = { if (!isTimerLocked) timerMinutes = it },
                    enabled = !isTimerLocked,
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
                    onValueChange = { if (!isLaunchLimitLocked) launchLimit = it },
                    enabled = !isLaunchLimitLocked,
                    valueRange = 0f..50f,
                    steps = 49,
                )

                Text("Reminder style", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReminderType.entries.forEach { option ->
                        FilterChip(
                            selected = reminderType == option,
                            onClick = { reminderType = option },
                            label = { Text(option.name.lowercase().replace('_', ' ')) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Allow internet access", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = canAccessInternet,
                        onCheckedChange = { canAccessInternet = it },
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        timerMinutes.roundToInt() * 60,
                        launchLimit.roundToInt(),
                        reminderType,
                        canAccessInternet,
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
}
