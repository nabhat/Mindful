package com.mindful.android.ui.routines

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.RecapType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.ui.wellbeing.WellbeingTab
import com.mindful.android.ui.wellbeing.WellbeingUiState

@Composable
fun RoutinesTab(
    selectedSection: Int,
    onSelectSection: (Int) -> Unit,
    wellbeingState: WellbeingUiState,
    bedtimeState: BedtimeUiState,
    notificationsState: NotificationsUiState,
    installedApps: List<AppInfoItem>,
    parentalControls: ParentalControlsEntity = ParentalControlsEntity(),
    onToggleFeature: (PlatformFeatures) -> Unit,
    onSetAllowedShortsTimeSec: (Int) -> Unit,
    onToggleBlockNsfwSites: () -> Unit,
    onAddWebsite: (String, Boolean) -> Unit,
    onRemoveBlockedWebsite: (String) -> Unit,
    onSetBedtimeStart: (Int) -> Unit,
    onSetBedtimeEnd: (Int) -> Unit,
    onToggleBedtimeDay: (Int) -> Unit,
    onSetBedtimeDnd: (Boolean) -> Unit,
    onToggleBedtimeApp: (String) -> Unit,
    onSetBedtimeEnabled: (Boolean) -> Unit,
    onSearchNotifications: (String) -> Unit,
    onSetRecapType: (RecapType) -> Unit,
    onToggleStoreNonBatched: () -> Unit,
    onToggleBatchedApp: (String) -> Unit,
    onAddNotificationSchedule: (String, Int, Boolean) -> Unit,
    onToggleNotificationSchedule: (Int) -> Unit,
    onRemoveNotificationSchedule: (Int) -> Unit,
    onMarkAllNotificationsRead: () -> Unit,
    onDeleteNotification: (Int) -> Unit,
    onOpenNotification: (NotificationEntity) -> Unit,
    onRefreshNotifications: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedSection == 0,
                onClick = { onSelectSection(0) },
                label = { Text("Blocking") },
            )
            FilterChip(
                selected = selectedSection == 1,
                onClick = { onSelectSection(1) },
                label = { Text("Bedtime") },
            )
            FilterChip(
                selected = selectedSection == 2,
                onClick = { onSelectSection(2) },
                label = { Text("Notifications") },
            )
        }

        when (selectedSection) {
            0 -> WellbeingTab(
                state = wellbeingState,
                parentalControls = parentalControls,
                onToggleFeature = onToggleFeature,
                onSetAllowedShortsTimeSec = onSetAllowedShortsTimeSec,
                onToggleBlockNsfwSites = onToggleBlockNsfwSites,
                onAddWebsite = onAddWebsite,
                onRemoveBlockedWebsite = onRemoveBlockedWebsite,
            )

            1 -> BedtimeSection(
                state = bedtimeState,
                installedApps = installedApps,
                parentalControls = parentalControls,
                onSetStartMinutes = onSetBedtimeStart,
                onSetEndMinutes = onSetBedtimeEnd,
                onToggleDay = onToggleBedtimeDay,
                onSetShouldStartDnd = onSetBedtimeDnd,
                onToggleDistractingApp = onToggleBedtimeApp,
                onSetScheduleEnabled = onSetBedtimeEnabled,
            )

            2 -> NotificationsSection(
                state = notificationsState,
                installedApps = installedApps,
                onSearchQueryChange = onSearchNotifications,
                onSetRecapType = onSetRecapType,
                onToggleStoreNonBatched = onToggleStoreNonBatched,
                onToggleBatchedApp = onToggleBatchedApp,
                onAddSchedule = onAddNotificationSchedule,
                onToggleSchedule = onToggleNotificationSchedule,
                onRemoveSchedule = onRemoveNotificationSchedule,
                onMarkAllRead = onMarkAllNotificationsRead,
                onDeleteNotification = onDeleteNotification,
                onOpenNotification = onOpenNotification,
                onRefresh = onRefreshNotifications,
            )
        }
    }
}
