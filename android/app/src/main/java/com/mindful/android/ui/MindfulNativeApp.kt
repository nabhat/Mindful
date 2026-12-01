package com.mindful.android.ui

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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mindful.android.MindfulCoreController
import com.mindful.android.ui.controls.ParentalControlsSection
import com.mindful.android.ui.controls.ParentalControlsViewModel
import com.mindful.android.ui.controls.RestrictionGroupsSection
import com.mindful.android.ui.controls.RestrictionGroupsViewModel
import com.mindful.android.ui.dashboard.AppsUsageTab
import com.mindful.android.ui.dashboard.DashboardTab
import com.mindful.android.ui.dashboard.DashboardViewModel
import com.mindful.android.ui.focus.FocusTab
import com.mindful.android.ui.focus.FocusViewModel
import com.mindful.android.ui.routines.BedtimeViewModel
import com.mindful.android.ui.routines.NotificationsViewModel
import com.mindful.android.ui.routines.RoutinesTab
import com.mindful.android.ui.wellbeing.WellbeingViewModel

data class PermissionCheckItem(
    val title: String,
    val isGranted: () -> Boolean,
    val request: () -> Unit,
)

private enum class HomeNavTab(val label: String) {
    DASHBOARD("Home"),
    APPS("Apps"),
    FOCUS("Focus"),
    ROUTINES("Routines"),
    PERMISSIONS("Setup"),
}

@Composable
fun MindfulNativeApp(
    controller: MindfulCoreController,
    dashboardViewModel: DashboardViewModel,
    focusViewModel: FocusViewModel,
    wellbeingViewModel: WellbeingViewModel,
    bedtimeViewModel: BedtimeViewModel,
    notificationsViewModel: NotificationsViewModel,
    restrictionGroupsViewModel: RestrictionGroupsViewModel,
    parentalControlsViewModel: ParentalControlsViewModel,
    isSelfRestart: Boolean,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var appsSubTab by remember { mutableIntStateOf(0) }
    var setupSubTab by remember { mutableIntStateOf(0) }
    val dashboardState by dashboardViewModel.uiState.collectAsState()
    val focusState by focusViewModel.uiState.collectAsState()
    val wellbeingState by wellbeingViewModel.uiState.collectAsState()
    val bedtimeState by bedtimeViewModel.uiState.collectAsState()
    val notificationsState by notificationsViewModel.uiState.collectAsState()
    val groupsState by restrictionGroupsViewModel.uiState.collectAsState()
    val parentalState by parentalControlsViewModel.uiState.collectAsState()

    MaterialTheme {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    HomeNavTab.entries.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Text(tab.label.take(1)) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when (HomeNavTab.entries[selectedTab]) {
                    HomeNavTab.DASHBOARD -> DashboardTab(
                        state = dashboardState,
                        isSelfRestart = isSelfRestart,
                        onRefresh = { dashboardViewModel.refresh() },
                        onOpenAppsTab = { selectedTab = HomeNavTab.APPS.ordinal },
                        onOpenPermissionsTab = { selectedTab = HomeNavTab.PERMISSIONS.ordinal },
                    )

                    HomeNavTab.APPS -> Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = appsSubTab == 0,
                                onClick = { appsSubTab = 0 },
                                label = { Text("Single Apps") },
                            )
                            FilterChip(
                                selected = appsSubTab == 1,
                                onClick = { appsSubTab = 1 },
                                label = { Text("Groups (${groupsState.groups.size})") },
                            )
                        }
                        if (appsSubTab == 0) {
                            AppsUsageTab(
                                state = dashboardState,
                                onSearchQueryChange = dashboardViewModel::updateSearchQuery,
                                onSortTypeChange = dashboardViewModel::updateSortType,
                                onToggleIncludeUnused = dashboardViewModel::toggleIncludeUnused,
                                onSaveAppLimits = dashboardViewModel::saveAppLimits,
                            )
                        } else {
                            RestrictionGroupsSection(
                                state = groupsState,
                                installedApps = dashboardState.allApps,
                                onCreateGroup = restrictionGroupsViewModel::createGroup,
                                onUpdateGroup = restrictionGroupsViewModel::updateGroup,
                                onDeleteGroup = restrictionGroupsViewModel::deleteGroup,
                            )
                        }
                    }

                    HomeNavTab.FOCUS -> FocusTab(
                        state = focusState,
                        installedApps = dashboardState.allApps,
                        onSelectSessionType = focusViewModel::setSessionType,
                        onSelectDurationSec = focusViewModel::setSessionDurationSec,
                        onToggleDnd = focusViewModel::setShouldStartDnd,
                        onToggleEnforce = focusViewModel::setEnforceSession,
                        onToggleDistractingApp = focusViewModel::toggleDistractingApp,
                        onStartSession = { focusViewModel.startSession() },
                        onUpdateReflection = focusViewModel::updateReflection,
                        onFinishOrGiveUpSession = { success ->
                            focusViewModel.finishOrGiveUpSession(isSuccessful = success)
                        },
                    )

                    HomeNavTab.ROUTINES -> RoutinesTab(
                        wellbeingState = wellbeingState,
                        bedtimeState = bedtimeState,
                        notificationsState = notificationsState,
                        installedApps = dashboardState.allApps,
                        onToggleFeature = wellbeingViewModel::toggleFeature,
                        onSetAllowedShortsTimeSec = wellbeingViewModel::setAllowedShortsTimeSec,
                        onToggleBlockNsfwSites = wellbeingViewModel::toggleBlockNsfwSites,
                        onAddWebsite = wellbeingViewModel::addWebsite,
                        onRemoveBlockedWebsite = wellbeingViewModel::removeBlockedWebsite,
                        onSetBedtimeStart = bedtimeViewModel::setStartTime,
                        onSetBedtimeEnd = bedtimeViewModel::setEndTime,
                        onToggleBedtimeDay = bedtimeViewModel::toggleDay,
                        onSetBedtimeDnd = bedtimeViewModel::setShouldStartDnd,
                        onToggleBedtimeApp = bedtimeViewModel::toggleDistractingApp,
                        onSetBedtimeEnabled = bedtimeViewModel::setScheduleEnabled,
                        onSearchNotifications = { notificationsViewModel.updateSearchQuery(it) },
                        onSetRecapType = notificationsViewModel::setRecapType,
                        onToggleStoreNonBatched = notificationsViewModel::toggleStoreNonBatched,
                        onToggleBatchedApp = notificationsViewModel::toggleBatchedApp,
                        onAddNotificationSchedule = notificationsViewModel::addSchedule,
                        onToggleNotificationSchedule = notificationsViewModel::toggleSchedule,
                        onRemoveNotificationSchedule = notificationsViewModel::removeSchedule,
                        onMarkAllNotificationsRead = notificationsViewModel::markAllRead,
                        onDeleteNotification = notificationsViewModel::deleteNotification,
                        onOpenNotification = { controller.openAppWithNotificationThread(it.toModel()) },
                        onRefreshNotifications = { notificationsViewModel.refresh() },
                    )

                    HomeNavTab.PERMISSIONS -> Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = setupSubTab == 0,
                                onClick = { setupSubTab = 0 },
                                label = { Text("Permissions") },
                            )
                            FilterChip(
                                selected = setupSubTab == 1,
                                onClick = { setupSubTab = 1 },
                                label = { Text("Parental") },
                            )
                        }
                        if (setupSubTab == 0) {
                            PermissionsTab(controller = controller)
                        } else {
                            ParentalControlsSection(
                                state = parentalState,
                                onToggleProtectedAccess = parentalControlsViewModel::toggleProtectedAccess,
                                onToggleInvincibleMode = parentalControlsViewModel::toggleInvincibleMode,
                                onSetUninstallWindowTime = parentalControlsViewModel::setUninstallWindowTime,
                                onSetInvincibleWindowTime = parentalControlsViewModel::setInvincibleWindowTime,
                                onToggleIncludeAppsTimer = parentalControlsViewModel::toggleIncludeAppsTimer,
                                onToggleIncludeAppsLaunchLimit = parentalControlsViewModel::toggleIncludeAppsLaunchLimit,
                                onToggleIncludeAppsActivePeriod = parentalControlsViewModel::toggleIncludeAppsActivePeriod,
                                onToggleIncludeGroupsTimer = parentalControlsViewModel::toggleIncludeGroupsTimer,
                                onToggleIncludeGroupsActivePeriod = parentalControlsViewModel::toggleIncludeGroupsActivePeriod,
                                onToggleIncludeShortsTimer = parentalControlsViewModel::toggleIncludeShortsTimer,
                                onToggleIncludeBedtimeSchedule = parentalControlsViewModel::toggleIncludeBedtimeSchedule,
                                onRequestAdmin = parentalControlsViewModel::requestAdmin,
                                onDisableAdmin = parentalControlsViewModel::disableAdmin,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionsTab(controller: MindfulCoreController) {
    var refreshTick by remember { mutableIntStateOf(0) }
    var quickTileMessage by remember { mutableStateOf<String?>(null) }

    val permissions = remember(refreshTick) {
        listOf(
            PermissionCheckItem(
                title = "Usage Access",
                isGranted = { controller.getAndAskUsageAccessPermission(false) },
                request = { controller.getAndAskUsageAccessPermission(true) },
            ),
            PermissionCheckItem(
                title = "Accessibility Service",
                isGranted = { controller.getAndAskAccessibilityPermission(false) },
                request = { controller.getAndAskAccessibilityPermission(true) },
            ),
            PermissionCheckItem(
                title = "Display Over Other Apps",
                isGranted = { controller.getAndAskDisplayOverlayPermission(false) },
                request = { controller.getAndAskDisplayOverlayPermission(true) },
            ),
            PermissionCheckItem(
                title = "Notification Listener",
                isGranted = { controller.getAndAskNotificationAccessPermission(false) },
                request = { controller.getAndAskNotificationAccessPermission(true) },
            ),
            PermissionCheckItem(
                title = "VPN (Internet Blocker)",
                isGranted = { controller.getAndAskVpnPermission(false) },
                request = { controller.getAndAskVpnPermission(true) },
            ),
            PermissionCheckItem(
                title = "Exact Alarms",
                isGranted = { controller.getAndAskExactAlarmPermission(false) },
                request = { controller.getAndAskExactAlarmPermission(true) },
            ),
            PermissionCheckItem(
                title = "Ignore Battery Optimization",
                isGranted = { controller.getAndAskIgnoreBatteryOptimizationPermission(false) },
                request = { controller.getAndAskIgnoreBatteryOptimizationPermission(true) },
            ),
            PermissionCheckItem(
                title = "Do Not Disturb Access",
                isGranted = { controller.getAndAskDndPermission(false) },
                request = { controller.getAndAskDndPermission(true) },
            ),
            PermissionCheckItem(
                title = "Device Admin (Tamper Protection)",
                isGranted = { controller.getAndAskAdminPermission(false) },
                request = { controller.getAndAskAdminPermission(true) },
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Permissions & System Services",
            style = MaterialTheme.typography.headlineSmall,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { refreshTick++ }) {
                Text("Refresh Status")
            }
            OutlinedButton(
                onClick = {
                    controller.promptForQuickFocusTile { added ->
                        quickTileMessage = if (added) {
                            "Quick Focus tile added."
                        } else {
                            "Quick Focus tile already added or unavailable."
                        }
                    }
                },
            ) {
                Text("Add Quick Tile")
            }
        }

        quickTileMessage?.let { msg ->
            Text(text = msg, style = MaterialTheme.typography.bodySmall)
        }

        permissions.forEach { item ->
            val granted = item.isGranted()
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (granted) "Granted" else "Not granted",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (!granted) {
                        Button(
                            onClick = {
                                item.request()
                                refreshTick++
                            },
                        ) {
                            Text("Grant")
                        }
                    }
                }
            }
        }
    }
}
