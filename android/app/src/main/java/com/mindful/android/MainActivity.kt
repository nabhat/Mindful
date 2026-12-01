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
import com.mindful.android.data.local.MindfulDatabase
import com.mindful.android.data.repository.AppRestrictionsRepository
import com.mindful.android.data.repository.BedtimeRepository
import com.mindful.android.data.repository.ControllerBedtimeServiceTarget
import com.mindful.android.data.repository.ControllerFocusServiceTarget
import com.mindful.android.data.repository.ControllerNotificationServiceTarget
import com.mindful.android.data.repository.ControllerWellbeingServiceTarget
import com.mindful.android.data.repository.FocusRepository
import com.mindful.android.data.repository.MindfulControllerSyncTarget
import com.mindful.android.data.repository.NotificationsRepository
import com.mindful.android.data.repository.WellbeingRepository
import com.mindful.android.helpers.AlarmTasksSchedulingHelper.scheduleMidnightResetTask
import com.mindful.android.helpers.device.NotificationHelper
import com.mindful.android.helpers.storage.SharedPrefsHelper
import com.mindful.android.ui.MindfulNativeApp
import com.mindful.android.ui.dashboard.ControllerDashboardDataSource
import com.mindful.android.ui.dashboard.DashboardViewModel
import com.mindful.android.ui.focus.FocusViewModel
import com.mindful.android.ui.routines.BedtimeViewModel
import com.mindful.android.ui.routines.NotificationsViewModel
import com.mindful.android.ui.wellbeing.WellbeingViewModel

class MainActivity : AppCompatActivity() {
    private lateinit var coreController: MindfulCoreController
    private lateinit var dashboardViewModel: DashboardViewModel
    private lateinit var focusViewModel: FocusViewModel
    private lateinit var wellbeingViewModel: WellbeingViewModel
    private lateinit var bedtimeViewModel: BedtimeViewModel
    private lateinit var notificationsViewModel: NotificationsViewModel
    private lateinit var vpnPermissionLauncher: ActivityResultLauncher<Intent>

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
        val restrictionsRepository = AppRestrictionsRepository(
            dao = database.appRestrictionDao(),
            syncTarget = MindfulControllerSyncTarget(coreController),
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

        // Schedule midnight 12 task if already not scheduled
        scheduleMidnightResetTask(this, true)

        super.onCreate(savedInstanceState)

        val isSelfRestart =
            intent.getBooleanExtra(AppConstants.INTENT_EXTRA_IS_SELF_RESTART, false)

        setContent {
            MindfulNativeApp(
                controller = coreController,
                dashboardViewModel = dashboardViewModel,
                focusViewModel = focusViewModel,
                wellbeingViewModel = wellbeingViewModel,
                bedtimeViewModel = bedtimeViewModel,
                notificationsViewModel = notificationsViewModel,
                isSelfRestart = isSelfRestart,
            )
        }
    }

    override fun onDestroy() {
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
