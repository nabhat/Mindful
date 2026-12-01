/*
 *
 *  *
 *  *  * Copyright (c) 2024 Mindful (https://github.com/akaMrNagar/Mindful)
 *  *  * Author : Pawan Nagar (https://github.com/akaMrNagar)
 *  *  *
 *  *  * This source code is licensed under the GPL-2.0 license license found in the
 *  *  * LICENSE file in the root directory of this source tree.
 *  *
 *
 */
package com.mindful.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import com.mindful.android.data.local.MindfulDatabase
import com.mindful.android.data.repository.AppRestrictionsRepository
import com.mindful.android.data.repository.BedtimeRepository
import com.mindful.android.data.repository.ControllerBedtimeServiceTarget
import com.mindful.android.data.repository.ControllerFocusServiceTarget
import com.mindful.android.data.repository.ControllerGroupsServiceSyncTarget
import com.mindful.android.data.repository.ControllerNotificationServiceTarget
import com.mindful.android.data.repository.ControllerSettingsServiceTarget
import com.mindful.android.data.repository.ControllerWellbeingServiceTarget
import com.mindful.android.data.repository.FocusRepository
import com.mindful.android.data.repository.MindfulControllerSyncTarget
import com.mindful.android.data.repository.NotificationsRepository
import com.mindful.android.data.repository.ParentalControlsRepository
import com.mindful.android.data.repository.RestrictionGroupsRepository
import com.mindful.android.data.repository.SettingsRepository
import com.mindful.android.data.repository.SharedPrefsCrashLogStore
import com.mindful.android.data.repository.WellbeingRepository
import com.mindful.android.domain.navigation.DeepLinkDestination
import com.mindful.android.domain.navigation.MindfulDeepLinkParser
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting
import com.mindful.android.helpers.AlarmTasksSchedulingHelper.scheduleMidnightResetTask
import com.mindful.android.helpers.device.NotificationHelper
import com.mindful.android.helpers.storage.SharedPrefsHelper
import com.mindful.android.ui.MindfulNativeApp
import com.mindful.android.ui.auth.BiometricAuthHelper
import com.mindful.android.ui.auth.ProtectedAccessController
import com.mindful.android.ui.controls.ParentalControlsViewModel
import com.mindful.android.ui.controls.RestrictionGroupsViewModel
import com.mindful.android.ui.dashboard.ControllerDashboardDataSource
import com.mindful.android.ui.dashboard.DashboardViewModel
import com.mindful.android.ui.focus.FocusViewModel
import com.mindful.android.ui.routines.BedtimeViewModel
import com.mindful.android.ui.routines.NotificationsViewModel
import com.mindful.android.ui.settings.SettingsViewModel
import com.mindful.android.ui.wellbeing.WellbeingViewModel

class MainActivity : AppCompatActivity() {
    private lateinit var coreController: MindfulCoreController
    private lateinit var dashboardViewModel: DashboardViewModel
    private lateinit var focusViewModel: FocusViewModel
    private lateinit var wellbeingViewModel: WellbeingViewModel
    private lateinit var bedtimeViewModel: BedtimeViewModel
    private lateinit var notificationsViewModel: NotificationsViewModel
    private lateinit var restrictionGroupsViewModel: RestrictionGroupsViewModel
    private lateinit var parentalControlsViewModel: ParentalControlsViewModel
    private lateinit var settingsViewModel: SettingsViewModel
    private lateinit var protectedAccessController: ProtectedAccessController
    private lateinit var vpnPermissionLauncher: ActivityResultLauncher<Intent>

    private var deepLinkDestination by mutableStateOf<DeepLinkDestination?>(null)
    private var deepLinkNonce by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Store uncaught exceptions, then delegate to the system handler so crashes aren't silently frozen
        val defaultExceptionHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread: Thread, exception: Throwable ->
            runCatching { SharedPrefsHelper.insertCrashLogToPrefs(this, exception) }
            defaultExceptionHandler?.uncaughtException(thread, exception)
        }

        // Register notification channels
        NotificationHelper.registerNotificationChannels(this)

        // Register VPN permission launcher
        vpnPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { }

        // Initialize native core controller and bind to services
        coreController = MindfulCoreController(
            context = this,
            activity = this,
            vpnPermLauncher = vpnPermissionLauncher
        )

        val database = MindfulDatabase.getInstance(this)
        lateinit var syncAllTamperState: () -> Unit
        val restrictionsRepository = AppRestrictionsRepository(
            dao = database.appRestrictionDao(),
            syncTarget = MindfulControllerSyncTarget(coreController),
            onHardBlockChanged = { syncAllTamperState() },
        )
        dashboardViewModel = DashboardViewModel(
            dataSource = ControllerDashboardDataSource(coreController, database),
            restrictionsRepository = restrictionsRepository,
        )
        focusViewModel = FocusViewModel(
            repository = FocusRepository(
                focusDao = database.focusDao(),
                uniqueConfigDao = database.uniqueConfigDao(),
                serviceTarget = ControllerFocusServiceTarget(coreController),
            ),
        )
        wellbeingViewModel = WellbeingViewModel(
            repository = WellbeingRepository(
                uniqueConfigDao = database.uniqueConfigDao(),
                serviceTarget = ControllerWellbeingServiceTarget(coreController),
                onHardBlockChanged = { syncAllTamperState() },
            ),
            shortsScreenTimeProvider = { coreController.getShortsScreenTimeMs() },
        )
        bedtimeViewModel = BedtimeViewModel(
            repository = BedtimeRepository(
                uniqueConfigDao = database.uniqueConfigDao(),
                serviceTarget = ControllerBedtimeServiceTarget(coreController),
            ),
        )
        notificationsViewModel = NotificationsViewModel(
            repository = NotificationsRepository(
                notificationDao = database.notificationDao(),
                uniqueConfigDao = database.uniqueConfigDao(),
                serviceTarget = ControllerNotificationServiceTarget(coreController),
            ),
        )
        restrictionGroupsViewModel = RestrictionGroupsViewModel(
            repository = RestrictionGroupsRepository(
                groupDao = database.restrictionGroupDao(),
                appRestrictionDao = database.appRestrictionDao(),
                syncTarget = ControllerGroupsServiceSyncTarget(coreController),
            ),
        )
        val syncTamperProtectionPayload: (
            com.mindful.android.data.local.entities.ParentalControlsEntity,
            com.mindful.android.data.local.entities.WellbeingEntity,
            List<com.mindful.android.data.local.entities.AppRestrictionEntity>,
        ) -> Unit = { controls, wellbeing, restrictions ->
            val maxHardBlockUntil = HardBlockPolicy.computeMaxHardBlockUntilMs(
                controls = controls,
                wellbeing = wellbeing,
                restrictions = restrictions,
            )
            val payload = JSONObject().apply {
                put("blockUninstallInSettings", controls.blockUninstallInSettings)
                put("uninstallWindowTime", controls.uninstallWindowTime)
                put(
                    "parentalHardLockUntilMs",
                    controls.hardLockedSettings[HardLockedSetting.PARENTAL_CONTROLS.key] ?: 0L,
                )
                put("activeHardBlockUntilMs", maxHardBlockUntil)
            }.toString()
            coreController.updateTamperProtectionJson(payload)
        }
        syncAllTamperState = {
            val controls = database.uniqueConfigDao().loadParentalControls()
                ?: com.mindful.android.data.local.entities.ParentalControlsEntity()
            val wellbeing = database.uniqueConfigDao().loadWellbeing()
                ?: com.mindful.android.data.local.entities.WellbeingEntity()
            val restrictions = database.appRestrictionDao().fetchAll()
            syncTamperProtectionPayload(controls, wellbeing, restrictions)
            parentalControlsViewModel.refresh()
        }
        val parentalControlsRepository = ParentalControlsRepository(
            uniqueConfigDao = database.uniqueConfigDao(),
            onControlsUpdated = { controls ->
                val wellbeing = database.uniqueConfigDao().loadWellbeing()
                    ?: com.mindful.android.data.local.entities.WellbeingEntity()
                val restrictions = database.appRestrictionDao().fetchAll()
                syncTamperProtectionPayload(controls, wellbeing, restrictions)
            },
        )
        parentalControlsViewModel = ParentalControlsViewModel(
            repository = parentalControlsRepository,
            isAdminGrantedProvider = { coreController.getAndAskAdminPermission(false) },
            requestAdminPermissionAction = { coreController.getAndAskAdminPermission(true) },
            disableAdminAction = { coreController.disableDeviceAdmin() },
            hasActiveHardBlockProvider = {
                HardBlockPolicy.hasAnyActiveHardBlock(
                    controls = database.uniqueConfigDao().loadParentalControls()
                        ?: com.mindful.android.data.local.entities.ParentalControlsEntity(),
                    wellbeing = database.uniqueConfigDao().loadWellbeing()
                        ?: com.mindful.android.data.local.entities.WellbeingEntity(),
                    restrictions = database.appRestrictionDao().fetchAll(),
                )
            },
        )
        val initialControls = runBlocking(Dispatchers.IO) {
            val controls = parentalControlsRepository.loadControls()
            val wellbeing = database.uniqueConfigDao().loadWellbeing()
                ?: com.mindful.android.data.local.entities.WellbeingEntity()
            val restrictions = database.appRestrictionDao().fetchAll()
            syncTamperProtectionPayload(controls, wellbeing, restrictions)
            controls
        }
        val initialProtectedAccess = initialControls.protectedAccess
        lateinit var authHelper: BiometricAuthHelper
        protectedAccessController = ProtectedAccessController(
            initialProtectedAccess = initialProtectedAccess,
            availabilityProvider = { authHelper.checkAvailability() },
            promptAction = { authHelper.showPrompt() },
        )
        authHelper = BiometricAuthHelper(
            activity = this,
            onSuccess = protectedAccessController::onAuthSucceeded,
            onFailure = protectedAccessController::onAuthError,
        )
        settingsViewModel = SettingsViewModel(
            repository = SettingsRepository(
                uniqueConfigDao = database.uniqueConfigDao(),
                crashLogDao = database.crashLogDao(),
                pendingCrashLogStore = SharedPrefsCrashLogStore(this),
                settingsSyncTarget = ControllerSettingsServiceTarget(coreController),
                appRestrictionDao = database.appRestrictionDao(),
                restrictionGroupDao = database.restrictionGroupDao(),
            ),
            appVersionProvider = {
                coreController.getDeviceInfo()["mindfulVersion"]?.toString() ?: "1.2.0"
            },
        )

        // Schedule midnight 12 task if already not scheduled
        scheduleMidnightResetTask(this, true)

        super.onCreate(savedInstanceState)

        handleDeepLinkIntent(intent)

        val isSelfRestart =
            intent.getBooleanExtra(AppConstants.INTENT_EXTRA_IS_SELF_RESTART, false)

        setContent {
            val authGateState by protectedAccessController.state.collectAsState()
            LaunchedEffect(Unit) {
                if (authGateState.isProtected && !authGateState.isUnlocked) {
                    protectedAccessController.requestUnlock()
                }
            }
            MindfulNativeApp(
                controller = coreController,
                dashboardViewModel = dashboardViewModel,
                focusViewModel = focusViewModel,
                wellbeingViewModel = wellbeingViewModel,
                bedtimeViewModel = bedtimeViewModel,
                notificationsViewModel = notificationsViewModel,
                restrictionGroupsViewModel = restrictionGroupsViewModel,
                parentalControlsViewModel = parentalControlsViewModel,
                settingsViewModel = settingsViewModel,
                deepLinkDestination = deepLinkDestination,
                deepLinkNonce = deepLinkNonce,
                isSelfRestart = isSelfRestart,
                authGateState = authGateState,
                onRequestUnlock = protectedAccessController::requestUnlock,
                onToggleProtectedAccess = {
                    val currentlyProtected = parentalControlsViewModel.uiState.value.controls.protectedAccess
                    protectedAccessController.requestToggleProtectedAccess(currentlyProtected) {
                        parentalControlsViewModel.toggleProtectedAccess()
                    }
                },
                onSyncProtectedAccess = protectedAccessController::onProtectedAccessChanged,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val parsed = MindfulDeepLinkParser.parse(intent?.dataString) ?: return
        deepLinkDestination = parsed
        deepLinkNonce++
    }

    override fun onDestroy() {
        settingsViewModel.dispose()
        parentalControlsViewModel.dispose()
        restrictionGroupsViewModel.dispose()
        notificationsViewModel.dispose()
        bedtimeViewModel.dispose()
        wellbeingViewModel.dispose()
        focusViewModel.dispose()
        dashboardViewModel.dispose()
        coreController.dispose()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "Mindful.MainActivity"
    }
}
