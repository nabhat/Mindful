package com.mindful.android.ui.routines

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.RecapType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.ui.theme.MindfulSegmentedTabs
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
    isAdminGranted: Boolean = true,
    onRequestAdmin: () -> Unit = {},
    onToggleFeature: (PlatformFeatures) -> Unit,
    onSetAllowedShortsTimeSec: (Int) -> Unit,
    onToggleBlockNsfwSites: () -> Unit,
    onLockNsfwForDays: (Int) -> Unit = {},
    onAddWebsite: (String, Boolean, Int) -> Unit,
    onLockWebsiteForDays: (String, Int) -> Unit = { _, _ -> },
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
        MindfulSegmentedTabs(
            labels = listOf("Blocking", "Bedtime", "Notifications"),
            selectedIndex = selectedSection,
            onSelect = onSelectSection,
        )

        when (selectedSection) {
            0 -> WellbeingTab(
                state = wellbeingState,
                parentalControls = parentalControls,
                isAdminGranted = isAdminGranted,
                onRequestAdmin = onRequestAdmin,
                onToggleFeature = onToggleFeature,
                onSetAllowedShortsTimeSec = onSetAllowedShortsTimeSec,
                onToggleBlockNsfwSites = onToggleBlockNsfwSites,
                onLockNsfwForDays = onLockNsfwForDays,
                onAddWebsite = onAddWebsite,
                onLockWebsiteForDays = onLockWebsiteForDays,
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
