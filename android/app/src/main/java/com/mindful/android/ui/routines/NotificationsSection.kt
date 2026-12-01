package com.mindful.android.ui.routines

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.enums.RecapType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.ui.theme.MindfulActionButton
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulListRow
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSearchField
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulSegmentedTabs
import com.mindful.android.ui.theme.MindfulTextField
import com.mindful.android.ui.theme.MindfulToggle
import com.mindful.android.ui.theme.MindfulToggleRow
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.ui.theme.MindfulViewingHeader
import com.mindful.android.ui.theme.OneUiBottomDialog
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
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MindfulViewingHeader(
            title = "${state.notifications.size} Messages",
            subtitle = "${state.settings.batchedApps.size} batched apps • ${state.settings.schedules.count { it.isActive }} active schedules",
            badge = "Notification Batching",
        )

        MindfulSegmentedTabs(
            labels = listOf("Inbox (${state.notifications.size})", "Schedules & Apps"),
            selectedIndex = subTab,
            onSelect = { subTab = it },
        )

        if (subTab == 0) {
            MindfulSearchField(
                query = state.searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Search notifications...",
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MindfulActionButton(
                    text = "Refresh",
                    onClick = onRefresh,
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                if (state.notifications.any { !it.isRead }) {
                    MindfulActionButton(
                        text = "Mark All Read",
                        onClick = onMarkAllRead,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (state.notifications.isEmpty()) {
                MindfulCard {
                    Text(
                        text = "No stored notifications for the last 24 hours.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                MindfulGroupedBlock {
                    state.notifications.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenNotification(item) }
                                .padding(horizontal = 18.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = item.title.ifBlank { item.packageName },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.content.isNotBlank()) {
                                    Text(
                                        text = item.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                MindfulPillBadge(
                                    text = if (item.isRead) "Read" else "Unread",
                                    color = if (item.isRead) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                )
                            }
                            MindfulChip(
                                label = "Delete",
                                selected = false,
                                accent = MindfulTokens.RoseRed,
                                onClick = { onDeleteNotification(item.id) },
                            )
                        }
                        if (index < state.notifications.lastIndex) {
                            MindfulInsetDivider()
                        }
                    }
                }
            }
        } else {
            MindfulSectionHeader(title = "Recap & History")
            MindfulGroupedBlock {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Recap Notification Style",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MindfulChip(
                            label = "Summary Only",
                            selected = state.settings.recapType == RecapType.SUMMERY_ONLY,
                            onClick = { onSetRecapType(RecapType.SUMMERY_ONLY) },
                        )
                        MindfulChip(
                            label = "All Notifications",
                            selected = state.settings.recapType == RecapType.ALL_NOTIFICATIONS,
                            onClick = { onSetRecapType(RecapType.ALL_NOTIFICATIONS) },
                        )
                    }
                }

                MindfulInsetDivider()

                MindfulToggleRow(
                    title = "Store Non-Batched History",
                    subtitle = "Keep history even for unbatched apps",
                    checked = state.settings.storeNonBatchedToo,
                    onCheckedChange = { onToggleStoreNonBatched() },
                )

                MindfulInsetDivider()

                MindfulListRow(
                    title = "Batched Apps",
                    trailingText = "${state.settings.batchedApps.size} selected",
                    showChevron = true,
                    onClick = { showBatchedAppsPicker = true },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MindfulSectionHeader(title = "Delivery Schedules")
            }
            MindfulActionButton(
                text = "Add Delivery Schedule",
                onClick = { showNewScheduleDialog = true },
                filled = false,
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.settings.schedules.isNotEmpty()) {
                MindfulGroupedBlock {
                    state.settings.schedules.forEachIndexed { index, schedule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = schedule.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = formatMinutesOfDay(schedule.todMinutes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            MindfulChip(
                                label = "Remove",
                                selected = false,
                                accent = MindfulTokens.RoseRed,
                                onClick = { onRemoveSchedule(index) },
                            )
                            MindfulToggle(
                                checked = schedule.isActive,
                                onCheckedChange = { onToggleSchedule(index) },
                            )
                        }
                        if (index < state.settings.schedules.lastIndex) {
                            MindfulInsetDivider()
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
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
        OneUiBottomDialog(onDismissRequest = { showNewScheduleDialog = false }) {
            Text(
                text = "New Batch Schedule",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            MindfulTextField(
                value = label,
                onValueChange = { label = it },
                label = "Label",
                placeholder = "e.g. Lunch",
            )
            MindfulActionButton(
                text = "Time: ${formatMinutesOfDay(todMinutes)}",
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> todMinutes = hour * 60 + minute },
                        todMinutes / 60,
                        todMinutes % 60,
                        false,
                    ).show()
                },
                filled = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MindfulActionButton(
                    text = "Cancel",
                    onClick = { showNewScheduleDialog = false },
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                MindfulActionButton(
                    text = "Save",
                    enabled = label.isNotBlank(),
                    onClick = {
                        onAddSchedule(label, todMinutes, true)
                        showNewScheduleDialog = false
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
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
    return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, amPm)
}
