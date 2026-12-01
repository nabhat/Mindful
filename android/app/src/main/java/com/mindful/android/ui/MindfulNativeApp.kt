package com.mindful.android.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import com.mindful.android.ui.settings.MindfulThemePalette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindful.android.MindfulCoreController
import com.mindful.android.domain.navigation.DeepLinkDestination
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import com.mindful.android.ui.auth.AuthGateState
import com.mindful.android.ui.controls.ParentalControlsSection
import com.mindful.android.ui.controls.ParentalControlsViewModel
import com.mindful.android.ui.controls.RestrictionGroupsSection
import com.mindful.android.ui.controls.RestrictionGroupsViewModel
import com.mindful.android.ui.dashboard.AppsUsageTab
import com.mindful.android.ui.dashboard.DashboardTab
import com.mindful.android.ui.dashboard.DashboardViewModel
import com.mindful.android.ui.focus.FocusTab
import com.mindful.android.ui.focus.FocusViewModel
import com.mindful.android.ui.onboarding.OnboardingScreen
import com.mindful.android.ui.routines.BedtimeViewModel
import com.mindful.android.ui.routines.NotificationsViewModel
import com.mindful.android.ui.routines.RoutinesTab
import com.mindful.android.ui.settings.SettingsSection
import com.mindful.android.ui.settings.SettingsViewModel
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
    settingsViewModel: SettingsViewModel,
    deepLinkDestination: DeepLinkDestination?,
    deepLinkNonce: Int,
    isSelfRestart: Boolean,
    authGateState: AuthGateState = AuthGateState(),
    onRequestUnlock: () -> Unit = {},
    onToggleProtectedAccess: () -> Unit = parentalControlsViewModel::toggleProtectedAccess,
    onSyncProtectedAccess: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val dashboardState by dashboardViewModel.uiState.collectAsState()
    val focusState by focusViewModel.uiState.collectAsState()
    val wellbeingState by wellbeingViewModel.uiState.collectAsState()
    val bedtimeState by bedtimeViewModel.uiState.collectAsState()
    val notificationsState by notificationsViewModel.uiState.collectAsState()
    val groupsState by restrictionGroupsViewModel.uiState.collectAsState()
    val parentalState by parentalControlsViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var appsSubTab by remember { mutableIntStateOf(0) }
    var routinesSubTab by remember { mutableIntStateOf(0) }
    var setupSubTab by remember { mutableIntStateOf(0) }
    var appliedInitialHomeTab by remember { mutableStateOf(false) }

    LaunchedEffect(parentalState.controls.protectedAccess) {
        onSyncProtectedAccess(parentalState.controls.protectedAccess)
    }

    LaunchedEffect(settingsState.isLoading, deepLinkDestination) {
        if (!appliedInitialHomeTab && !settingsState.isLoading && deepLinkDestination == null) {
            appliedInitialHomeTab = true
            when (settingsState.settings.defaultHomeTab) {
                DefaultHomeTab.DASHBOARD -> selectedTab = HomeNavTab.DASHBOARD.ordinal
                DefaultHomeTab.STATISTICS -> {
                    selectedTab = HomeNavTab.APPS.ordinal
                    appsSubTab = 0
                }

                DefaultHomeTab.NOTIFICATIONS -> {
                    selectedTab = HomeNavTab.ROUTINES.ordinal
                    routinesSubTab = 2
                }

                DefaultHomeTab.BEDTIME -> {
                    selectedTab = HomeNavTab.ROUTINES.ordinal
                    routinesSubTab = 1
                }
            }
        }
    }

    LaunchedEffect(deepLinkDestination, deepLinkNonce) {
        when (deepLinkDestination) {
            DeepLinkDestination.Home -> selectedTab = HomeNavTab.DASHBOARD.ordinal
            DeepLinkDestination.Apps -> {
                selectedTab = HomeNavTab.APPS.ordinal
                appsSubTab = 0
            }

            is DeepLinkDestination.AppDetails -> {
                selectedTab = HomeNavTab.APPS.ordinal
                appsSubTab = 0
                dashboardViewModel.selectAppForDetails(deepLinkDestination.packageName)
            }

            DeepLinkDestination.Focus -> selectedTab = HomeNavTab.FOCUS.ordinal
            DeepLinkDestination.Blocking -> {
                selectedTab = HomeNavTab.ROUTINES.ordinal
                routinesSubTab = 0
            }

            DeepLinkDestination.Bedtime -> {
                selectedTab = HomeNavTab.ROUTINES.ordinal
                routinesSubTab = 1
            }

            DeepLinkDestination.Notifications -> {
                selectedTab = HomeNavTab.ROUTINES.ordinal
                routinesSubTab = 2
            }

            DeepLinkDestination.RestrictionGroups -> {
                selectedTab = HomeNavTab.APPS.ordinal
                appsSubTab = 1
            }

            DeepLinkDestination.ParentalControls -> {
                selectedTab = HomeNavTab.PERMISSIONS.ordinal
                setupSubTab = 1
            }

            DeepLinkDestination.Settings -> {
                selectedTab = HomeNavTab.PERMISSIONS.ordinal
                setupSubTab = 2
            }

            null -> Unit
        }
    }

    val isDark = when (settingsState.settings.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val baseScheme = when {
        settingsState.settings.useDynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> MindfulThemePalette.colorSchemeForAccent(
            accentName = settingsState.settings.accentColor,
            isDark = isDark,
        )
    }

    val colorScheme = if (isDark && settingsState.settings.useAmoledDark) {
        baseScheme.copy(background = Color.Black, surface = Color.Black)
    } else {
        baseScheme
    }

    MaterialTheme(colorScheme = colorScheme) {
        if (authGateState.isProtected && !authGateState.isUnlocked) {
            ProtectedAccessLockScreen(
                errorMessage = authGateState.errorMessage,
                onUnlock = onRequestUnlock,
            )
        } else if (settingsState.isLoading) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (!settingsState.settings.isOnboardingDone) {
            OnboardingScreen(
                permissions = remember(controller) { buildPermissionItems(controller) },
                onFinishOnboarding = settingsViewModel::markOnboardingDone,
            )
        } else {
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
                        onOpenAppsTab = {
                            selectedTab = HomeNavTab.APPS.ordinal
                            appsSubTab = 0
                        },
                        onOpenPermissionsTab = {
                            selectedTab = HomeNavTab.PERMISSIONS.ordinal
                            setupSubTab = 0
                        },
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
                                parentalControls = parentalState.controls,
                                restrictionGroups = groupsState.groups,
                                onSearchQueryChange = dashboardViewModel::updateSearchQuery,
                                onSortTypeChange = dashboardViewModel::updateSortType,
                                onToggleIncludeUnused = dashboardViewModel::toggleIncludeUnused,
                                onSelectApp = dashboardViewModel::selectAppForDetails,
                                onSaveAppLimits = dashboardViewModel::saveAppLimits,
                            )
                        } else {
                            RestrictionGroupsSection(
                                state = groupsState,
                                installedApps = dashboardState.allApps,
                                parentalControls = parentalState.controls,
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
                        selectedSection = routinesSubTab,
                        onSelectSection = { routinesSubTab = it },
                        wellbeingState = wellbeingState,
                        bedtimeState = bedtimeState,
                        notificationsState = notificationsState,
                        installedApps = dashboardState.allApps,
                        parentalControls = parentalState.controls,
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
                            FilterChip(
                                selected = setupSubTab == 2,
                                onClick = { setupSubTab = 2 },
                                label = { Text("Settings") },
                            )
                        }
                        when (setupSubTab) {
                            0 -> PermissionsTab(controller = controller)
                            1 -> ParentalControlsSection(
                                state = parentalState,
                                authErrorMessage = authGateState.errorMessage,
                                onToggleProtectedAccess = onToggleProtectedAccess,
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

                            else -> SettingsSection(
                                state = settingsState,
                                installedApps = dashboardState.allApps,
                                onSetThemeMode = settingsViewModel::setThemeMode,
                                onSetAccentColor = settingsViewModel::setAccentColor,
                                onToggleAmoledDark = settingsViewModel::toggleAmoledDark,
                                onToggleDynamicColors = settingsViewModel::toggleDynamicColors,
                                onSetDefaultHomeTab = settingsViewModel::setDefaultHomeTab,
                                onSetUsageHistoryWeeks = settingsViewModel::setUsageHistoryWeeks,
                                onSetLocaleCode = { code ->
                                    settingsViewModel.setLocaleCode(code)
                                    controller.updateLocale(code)
                                },
                                onOpenAutoStartSettings = {
                                    val opened = controller.openAutoStartSettings()
                                    if (!opened) {
                                        settingsViewModel.setStatusMessage(
                                            "Auto-start settings unavailable on this device; use Battery Optimization in Setup.",
                                        )
                                    }
                                },
                                onToggleExcludedApp = { pkg ->
                                    settingsViewModel.toggleExcludedApp(pkg)
                                    dashboardViewModel.refresh()
                                },
                                onTriggerEmergencyPause = settingsViewModel::triggerEmergencyPause,
                                onPrepareBackupExport = settingsViewModel::prepareBackupExport,
                                onImportBackupJson = { json ->
                                    settingsViewModel.importBackupJson(json) {
                                        dashboardViewModel.refresh()
                                        wellbeingViewModel.refresh()
                                        bedtimeViewModel.refresh()
                                        notificationsViewModel.refresh()
                                        restrictionGroupsViewModel.refresh()
                                        parentalControlsViewModel.refresh()
                                    }
                                },
                                onResetAllData = {
                                    settingsViewModel.resetAllData {
                                        dashboardViewModel.refresh()
                                        wellbeingViewModel.refresh()
                                        bedtimeViewModel.refresh()
                                        notificationsViewModel.refresh()
                                        restrictionGroupsViewModel.refresh()
                                        parentalControlsViewModel.refresh()
                                    }
                                },
                                onPrepareCrashLogsExport = { onReady ->
                                    settingsViewModel.prepareCrashLogsExport(
                                        deviceInfo = controller.getDeviceInfo(),
                                        onReady = onReady,
                                    )
                                },
                                onStatusMessage = settingsViewModel::setStatusMessage,
                                onRefreshCrashLogs = { settingsViewModel.refresh() },
                                onClearCrashLogs = settingsViewModel::clearCrashLogs,
                                onLaunchUrl = controller::launchUrl,
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ProtectedAccessLockScreen(
    errorMessage: String?,
    onUnlock: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Mindful Locked",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Verify your identity to access settings and controls.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onUnlock) {
                Text("Unlock")
            }
        }
    }
}

private fun buildPermissionItems(controller: MindfulCoreController): List<PermissionCheckItem> =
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

@Composable
private fun PermissionsTab(controller: MindfulCoreController) {
    var refreshTick by remember { mutableIntStateOf(0) }
    var quickTileMessage by remember { mutableStateOf<String?>(null) }

    val permissions = remember(refreshTick, controller) {
        buildPermissionItems(controller)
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
