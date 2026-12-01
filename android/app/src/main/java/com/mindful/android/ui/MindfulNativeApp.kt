package com.mindful.android.ui

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.mindful.android.ui.settings.MindfulThemePalette
import com.mindful.android.ui.theme.MindfulActionButton
import com.mindful.android.ui.theme.MindfulBottomBar
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulCircleIconButton
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulNavDestination
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulSegmentedTabs
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.ui.theme.MindfulViewingHeader
import com.mindful.android.ui.theme.OneUiCollapsingLayout
import com.mindful.android.utils.DateTimeUtils
import com.mindful.android.MindfulCoreController
import com.mindful.android.domain.navigation.DeepLinkDestination
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting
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
    val revoke: (() -> Unit)? = null,
)

private enum class HomeNavTab(
    val label: String,
    val icon: ImageVector,
) {
    DASHBOARD("Home", Icons.Rounded.Home),
    APPS("Apps", Icons.Rounded.Apps),
    FOCUS("Focus", Icons.Rounded.Bolt),
    ROUTINES("Routines", Icons.Rounded.NightlightRound),
    PERMISSIONS("Setup", Icons.Rounded.Tune),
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    MaterialTheme(colorScheme = colorScheme) {
        if (authGateState.isProtected && !authGateState.isUnlocked) {
            ProtectedAccessLockScreen(
                errorMessage = authGateState.errorMessage,
                onUnlock = onRequestUnlock,
            )
        } else if (settingsState.isLoading) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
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
            val guardsSummary = HardBlockPolicy.summarizeActiveGuards(
                controls = parentalState.controls,
                wellbeing = wellbeingState.wellbeing,
                restrictions = dashboardState.restrictions.values,
            )
            val statusText: String
            val statusColor: Color
            when {
                focusState.activeSession != null -> {
                    statusText = "FOCUS ON"
                    statusColor = MindfulTokens.EmeraldGreen
                }
                guardsSummary.totalHardLocks > 0 -> {
                    statusText = "${guardsSummary.totalHardLocks} HARD LOCK"
                    statusColor = MindfulTokens.RoseRed
                }
                guardsSummary.totalGuards > 0 -> {
                    statusText = "${guardsSummary.totalGuards} ACTIVE"
                    statusColor = MindfulTokens.EmeraldGreen
                }
                else -> {
                    statusText = "STANDBY"
                    statusColor = MaterialTheme.colorScheme.onSurfaceVariant
                }
            }

            val currentNavTab = HomeNavTab.entries[selectedTab]
            val (headerTitle, headerSubtitle) = when (currentNavTab) {
                HomeNavTab.DASHBOARD -> Pair(
                    if (isSelfRestart) "System Recovered" else "Mindful",
                    "${DateTimeUtils.secondsToTimeStr(dashboardState.totalUsage.screenTimeSec)} today • ${guardsSummary.totalGuards} active guards",
                )
                HomeNavTab.APPS -> if (appsSubTab == 0) {
                    Pair("Apps & Usage", "${guardsSummary.guardedAppsCount} guarded • ${dashboardState.filteredApps.size} shown")
                } else {
                    Pair("Restriction Groups", "${groupsState.groups.size} groups configured")
                }
                HomeNavTab.FOCUS -> Pair(
                    "Focus Studio",
                    if (focusState.activeSession != null) {
                        "Session running • ${focusState.profile.distractingApps.size} apps shielded"
                    } else {
                        "${focusState.focusMode.currentStreak}d streak • Ready to start"
                    },
                )
                HomeNavTab.ROUTINES -> when (routinesSubTab) {
                    0 -> Pair("Blocking", "${wellbeingState.wellbeing.blockedWebsites.size} sites • ${wellbeingState.wellbeing.blockedFeatures.size} shorts")
                    1 -> Pair("Bedtime", if (bedtimeState.schedule.isScheduleOn) "Schedule Active" else "Schedule Off")
                    else -> Pair("Notifications", "${notificationsState.notifications.size} messages")
                }
                HomeNavTab.PERMISSIONS -> when (setupSubTab) {
                    0 -> Pair("Permissions", "System guardians & Device Admin")
                    1 -> Pair(
                        "Parental & Locks",
                        if (parentalState.hasActiveHardBlock && parentalState.isAdminGranted) {
                            "Uninstall protection locked"
                        } else {
                            "Tamper protection & Hard Locks"
                        },
                    )
                    else -> Pair("Settings", "Theme, backups & diagnostics")
                }
            }
            val inAppDetails = currentNavTab == HomeNavTab.APPS && dashboardState.selectedAppPackage != null

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    MindfulBottomBar(
                        destinations = HomeNavTab.entries.map {
                            MindfulNavDestination(label = it.label, icon = it.icon)
                        },
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                    )
                },
            ) { innerPadding ->
            OneUiCollapsingLayout(
                extendedTitle = headerTitle,
                extendedSubtitle = headerSubtitle,
                toolbarTitle = headerTitle,
                resetKey = Triple(selectedTab, appsSubTab, setupSubTab to routinesSubTab),
                forceCollapsed = inAppDetails,
                badges = {
                    MindfulPillBadge(text = statusText, color = statusColor)
                    if (parentalState.controls.protectedAccess) {
                        MindfulPillBadge(
                            text = "PROTECTED",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                actions = {
                    MindfulCircleIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh dashboard",
                        onClick = { dashboardViewModel.refresh() },
                    )
                    MindfulCircleIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = {
                            selectedTab = HomeNavTab.PERMISSIONS.ordinal
                            setupSubTab = 2
                        },
                    )
                },
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                when (HomeNavTab.entries[selectedTab]) {
                    HomeNavTab.DASHBOARD -> DashboardTab(
                        state = dashboardState,
                        wellbeing = wellbeingState.wellbeing,
                        parentalControls = parentalState.controls,
                        isSelfRestart = isSelfRestart,
                        onRefresh = { dashboardViewModel.refresh() },
                        onOpenAppsTab = {
                            selectedTab = HomeNavTab.APPS.ordinal
                            appsSubTab = 0
                        },
                        onOpenFocusTab = {
                            selectedTab = HomeNavTab.FOCUS.ordinal
                        },
                        onOpenAppDetails = { pkg ->
                            selectedTab = HomeNavTab.APPS.ordinal
                            appsSubTab = 0
                            dashboardViewModel.selectAppForDetails(pkg)
                        },
                        onOpenWellbeingTab = {
                            selectedTab = HomeNavTab.ROUTINES.ordinal
                            routinesSubTab = 0
                        },
                        onOpenParentalTab = {
                            selectedTab = HomeNavTab.PERMISSIONS.ordinal
                            setupSubTab = 1
                        },
                        onOpenPermissionsTab = {
                            selectedTab = HomeNavTab.PERMISSIONS.ordinal
                            setupSubTab = 0
                        },
                    )

                    HomeNavTab.APPS -> Column(modifier = Modifier.fillMaxSize()) {
                        MindfulSegmentedTabs(
                            labels = listOf("Single Apps", "Groups (${groupsState.groups.size})"),
                            selectedIndex = appsSubTab,
                            onSelect = { appsSubTab = it },
                        )
                        if (appsSubTab == 0) {
                            AppsUsageTab(
                                state = dashboardState,
                                parentalControls = parentalState.controls,
                                restrictionGroups = groupsState.groups,
                                isAdminGranted = parentalState.isAdminGranted,
                                onRequestAdmin = parentalControlsViewModel::requestAdmin,
                                onSearchQueryChange = dashboardViewModel::updateSearchQuery,
                                onSortTypeChange = dashboardViewModel::updateSortType,
                                onToggleIncludeUnused = dashboardViewModel::toggleIncludeUnused,
                                onToggleOnlyGuarded = dashboardViewModel::toggleOnlyGuarded,
                                onSelectApp = dashboardViewModel::selectAppForDetails,
                                onHardBlockAppDays = dashboardViewModel::setAppHardBlockDays,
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
                        isAdminGranted = parentalState.isAdminGranted,
                        onRequestAdmin = parentalControlsViewModel::requestAdmin,
                        onToggleFeature = wellbeingViewModel::toggleFeature,
                        onSetAllowedShortsTimeSec = wellbeingViewModel::setAllowedShortsTimeSec,
                        onToggleBlockNsfwSites = { wellbeingViewModel.toggleBlockNsfwSites(parentalState.controls) },
                        onLockNsfwForDays = wellbeingViewModel::lockNsfwSitesForDays,
                        onAddWebsite = wellbeingViewModel::addWebsite,
                        onLockWebsiteForDays = wellbeingViewModel::lockWebsiteForDays,
                        onRemoveBlockedWebsite = { host ->
                            wellbeingViewModel.removeBlockedWebsite(host, parentalState.controls)
                        },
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
                        MindfulSegmentedTabs(
                            labels = listOf("Permissions", "Parental", "Settings"),
                            selectedIndex = setupSubTab,
                            onSelect = {
                                setupSubTab = it
                                if (it == 1) parentalControlsViewModel.refresh()
                            },
                        )
                        when (setupSubTab) {
                            0 -> PermissionsTab(
                                controller = controller,
                                canDisableAdmin = parentalState.canDisableAdmin,
                                hasActiveHardBlock = parentalState.hasActiveHardBlock,
                                onPermissionsChanged = { parentalControlsViewModel.refresh() },
                            )
                            1 -> ParentalControlsSection(
                                state = parentalState,
                                authErrorMessage = authGateState.errorMessage,
                                onToggleProtectedAccess = onToggleProtectedAccess,
                                onToggleBlockUninstallInSettings = parentalControlsViewModel::toggleBlockUninstallInSettings,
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
                                onLockSettingForDays = parentalControlsViewModel::lockSettingForDays,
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
}

@Composable
private fun ProtectedAccessLockScreen(
    errorMessage: String?,
    onUnlock: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                modifier = Modifier.size(88.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Protected Access",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
            MindfulPillBadge(
                text = "PROTECTED ACCESS",
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Mindful Locked",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Verify your identity to access restriction schedules, telemetry, and parental controls.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onUnlock,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Unlock Mindful", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun buildPermissionItems(
    controller: MindfulCoreController,
    canDisableAdmin: Boolean = true,
): List<PermissionCheckItem> =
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
            revoke = if (canDisableAdmin) {
                { controller.disableDeviceAdmin() }
            } else {
                null
            },
        ),
    )

@Composable
private fun PermissionsTab(
    controller: MindfulCoreController,
    canDisableAdmin: Boolean = true,
    hasActiveHardBlock: Boolean = false,
    onPermissionsChanged: () -> Unit = {},
) {
    var refreshTick by remember { mutableIntStateOf(0) }
    var quickTileMessage by remember { mutableStateOf<String?>(null) }

    val permissions = remember(refreshTick, controller, canDisableAdmin) {
        buildPermissionItems(controller, canDisableAdmin = canDisableAdmin)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val grantedCount = permissions.count { it.isGranted() }
        MindfulSectionHeader(
            title = "System Services",
            badge = "$grantedCount of ${permissions.size} Active",
            badgeColor = if (grantedCount == permissions.size) {
                MindfulTokens.EmeraldGreen
            } else {
                MindfulTokens.AmberYellow
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MindfulActionButton(
                text = "Refresh Status",
                onClick = { refreshTick++ },
                modifier = Modifier.weight(1f),
            )
            MindfulActionButton(
                text = "Add Quick Tile",
                onClick = {
                    controller.promptForQuickFocusTile { added ->
                        quickTileMessage = if (added) {
                            "Quick Focus tile added."
                        } else {
                            "Quick Focus tile already added or unavailable."
                        }
                    }
                },
                filled = false,
                modifier = Modifier.weight(1f),
            )
        }

        quickTileMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }

        MindfulGroupedBlock {
            permissions.forEachIndexed { index, item ->
                val granted = item.isGranted()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MindfulPillBadge(
                                text = if (granted) "Granted" else "Required",
                                color = if (granted) MindfulTokens.EmeraldGreen else MindfulTokens.AmberYellow,
                            )
                            if (item.title.startsWith("Device Admin") && granted && !canDisableAdmin) {
                                MindfulPillBadge(
                                    text = if (hasActiveHardBlock) "Hard-block locked" else "Locked",
                                    color = MindfulTokens.RoseRed,
                                )
                            }
                        }
                        if (item.title.startsWith("Device Admin")) {
                            Text(
                                text = when {
                                    granted && hasActiveHardBlock ->
                                        "Uninstall protection locked until Hard Block expires."
                                    granted ->
                                        "Can be disabled anytime when no Hard Block runs."
                                    hasActiveHardBlock ->
                                        "Enable Device Admin to block uninstalling during your Hard Block."
                                    else ->
                                        "Optional tamper protection; locks uninstall automatically while a Hard Block runs."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!granted) {
                        MindfulChip(
                            label = "Grant",
                            selected = true,
                            onClick = {
                                item.request()
                                refreshTick++
                                onPermissionsChanged()
                            },
                        )
                    } else if (item.revoke != null) {
                        MindfulChip(
                            label = "Disable",
                            selected = false,
                            onClick = {
                                item.revoke.invoke()
                                refreshTick++
                                onPermissionsChanged()
                            },
                        )
                    }
                }
                if (index < permissions.lastIndex) {
                    MindfulInsetDivider()
                }
            }
        }
    }
}
