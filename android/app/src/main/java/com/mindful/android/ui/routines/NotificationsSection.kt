package com.mindful.android.ui.routines

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.enums.RecapType
import com.mindful.android.models.AppInfoItem
import java.util.Locale

@Composable
fun NotificationsSection(
    state: NotificationsUiState,
    installedApps: List<AppInfoItem>,
    onSearchQueryChange: (String) -> Unit,
    onSetRecapType: (RecapType) -> Unit,
    onToggleStoreNonBatched: () -> Unit,
    onToggleBatchedApp: (String) -> Unit,
    onAddSchedule: (label: String, todMinutes: Int, isActive: Boolean) -> Unit,
    onToggleSchedule: (Int) -> Unit,
    onRemoveSchedule: (Int) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: (Int) -> Unit,
    onOpenNotification: (NotificationEntity) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    var showBatchedAppsPicker by remember { mutableStateOf(false) }
    var showNewScheduleDialog by remember { mutableStateOf(false) }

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
                text = "Notification Batching",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedButton(onClick = onRefresh) {
                Text("Refresh")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("Inbox (${state.notifications.size})") },
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("Schedules & Apps") },
            )
        }

        if (subTab == 0) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text("Search notifications") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.notifications.any { !it.isRead }) {
                OutlinedButton(
                    onClick = onMarkAllRead,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Mark All as Read")
                }
            }

            if (state.notifications.isEmpty()) {
                Text(
                    text = "No stored notifications for the last 24 hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.notifications.forEach { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNotification(item) },
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.title.ifBlank { item.packageName },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { onDeleteNotification(item.id) }) {
                                    Text("Delete")
                                }
                            }
                            if (item.content.isNotBlank()) {
                                Text(
                                    text = item.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${item.packageName} • ${if (item.isRead) "Read" else "Unread"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Recap Notification Style", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.settings.recapType == RecapType.SUMMERY_ONLY,
                            onClick = { onSetRecapType(RecapType.SUMMERY_ONLY) },
                            label = { Text("Summary Only") },
                        )
                        FilterChip(
                            selected = state.settings.recapType == RecapType.ALL_NOTIFICATIONS,
                            onClick = { onSetRecapType(RecapType.ALL_NOTIFICATIONS) },
                            label = { Text("All Notifications") },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Store non-batched history", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Keep notification history even for unbatched apps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.settings.storeNonBatchedToo,
                            onCheckedChange = { onToggleStoreNonBatched() },
                        )
                    }

                    OutlinedButton(
                        onClick = { showBatchedAppsPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Batched Apps (${state.settings.batchedApps.size} selected)")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Delivery Schedules", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { showNewScheduleDialog = true }) {
                    Text("Add")
                }
            }

            state.settings.schedules.forEachIndexed { index, schedule ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(schedule.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = formatMinutesOfDay(schedule.todMinutes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onRemoveSchedule(index) }) {
                                Text("Remove")
                            }
                            Switch(
                                checked = schedule.isActive,
                                onCheckedChange = { onToggleSchedule(index) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBatchedAppsPicker) {
        AppChecklistDialog(
            title = "Batched Apps",
            apps = installedApps,
            selectedPackages = state.settings.batchedApps.toSet(),
            onToggleApp = onToggleBatchedApp,
            onDismiss = { showBatchedAppsPicker = false },
        )
    }

    if (showNewScheduleDialog) {
        var label by remember { mutableStateOf("") }
        var todMinutes by remember { mutableIntStateOf(12 * 60) }
        AlertDialog(
            onDismissRequest = { showNewScheduleDialog = false },
            title = { Text("New Batch Schedule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Label (e.g. Lunch)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute -> todMinutes = hour * 60 + minute },
                                todMinutes / 60,
                                todMinutes % 60,
                                false,
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Time: ${formatMinutesOfDay(todMinutes)}")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = label.isNotBlank(),
                    onClick = {
                        onAddSchedule(label, todMinutes, true)
                        showNewScheduleDialog = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewScheduleDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
internal fun AppChecklistDialog(
    title: String,
    apps: List<AppInfoItem>,
    selectedPackages: Set<String>,
    onToggleApp: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        apps.distinctBy { it.packageName }.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }.sortedBy { it.name.lowercase() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search apps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = app.packageName in selectedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleApp(app.packageName) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleApp(app.packageName) },
                            )
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

internal fun formatMinutesOfDay(totalMinutes: Int): String {
    val safe = ((totalMinutes % (24 * 60)) + (24 * 60)) % (24 * 60)
    val hour24 = safe / 60
    val minute = safe % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.ENGLISH, "%02d:%02d %s", hour12, minute, amPm)
}
