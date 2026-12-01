package com.mindful.android

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.VpnService
import androidx.activity.result.ActivityResultLauncher
import com.mindful.android.enums.DndWakeLock
import com.mindful.android.generics.SafeServiceConnection
import com.mindful.android.generics.ServiceBinder
import com.mindful.android.helpers.AlarmTasksSchedulingHelper.cancelBedtimeRoutineTasks
import com.mindful.android.helpers.AlarmTasksSchedulingHelper.cancelNotificationBatchTask
import com.mindful.android.helpers.AlarmTasksSchedulingHelper.scheduleBedtimeRoutineTasks
import com.mindful.android.helpers.AlarmTasksSchedulingHelper.scheduleNotificationBatchTask
import com.mindful.android.helpers.device.DeviceAppsHelper.getDeviceAppInfos
import com.mindful.android.helpers.device.NewActivitiesLaunchHelper
import com.mindful.android.helpers.device.NotificationHelper
import com.mindful.android.helpers.device.PermissionsHelper
import com.mindful.android.helpers.storage.SharedPrefsHelper
import com.mindful.android.helpers.usages.AppsUsageHelper.getAppsUsageForInterval
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.BedtimeSchedule
import com.mindful.android.models.FocusSession
import com.mindful.android.models.Notification
import com.mindful.android.models.NotificationSettings
import com.mindful.android.models.RestrictionGroup
import com.mindful.android.services.notification.MindfulNotificationListenerService
import com.mindful.android.services.timer.EmergencyPauseService
import com.mindful.android.services.timer.FocusSessionService
import com.mindful.android.services.tracking.MindfulTrackerService
import com.mindful.android.services.vpn.MindfulVpnService
import com.mindful.android.utils.AppUtils
import com.mindful.android.utils.JsonUtils
import com.mindful.android.utils.Utils
import java.util.Locale

/**
 * Native Kotlin controller exposing Mindful's background services, usage stats,
 * restrictions, and permission helpers directly to Jetpack Compose ViewModels
 * and background workers (replacing the former Flutter MethodChannel handler).
 */
class MindfulCoreController(
    private val context: Context,
    private val activity: Activity? = null,
    private val vpnPermLauncher: ActivityResultLauncher<Intent>? = null,
) {
    private val focusServiceConn = SafeServiceConnection(
        context = context,
        serviceClass = FocusSessionService::class.java
    )

    private val trackerServiceConn = SafeServiceConnection(
        context = context,
        serviceClass = MindfulTrackerService::class.java
    )

    private val vpnServiceConn = SafeServiceConnection(
        context = context,
        serviceClass = MindfulVpnService::class.java
    )

    private val notificationServiceConn = SafeServiceConnection(
        context = context,
        serviceClass = MindfulNotificationListenerService::class.java
    )

    init {
        trackerServiceConn.bindService()
        vpnServiceConn.bindService()
        notificationServiceConn.bindService()
        focusServiceConn.bindService()
    }

    fun dispose() {
        trackerServiceConn.unBindService()
        vpnServiceConn.unBindService()
        notificationServiceConn.unBindService()
        focusServiceConn.unBindService()
    }

    fun updateLocale(languageCode: String) {
        if (languageCode.isNotEmpty()) {
            val newLocale = Locale(languageCode)
            Locale.setDefault(newLocale)
            val config = Configuration()
            config.setLocale(newLocale)
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
        }
    }

    fun updateExcludedApps(excludedAppsJson: String) {
        SharedPrefsHelper.getSetExcludedApps(context, excludedAppsJson)
    }

    fun getDeviceInfo(): Map<String, Any> = AppUtils.getDeviceInfoMap(context)

    fun getDeviceAppsInfo(onSuccess: (Any) -> Unit) {
        getDeviceAppInfos(context = context, onSuccess = onSuccess)
    }

    fun getAppsUsageForInterval(
        startMsEpoch: Long,
        endMsEpoch: Long,
        onSuccess: (MutableList<Map<String, Any>>) -> Unit,
    ) {
        getAppsUsageForInterval(
            context = context,
            startMsEpoch = startMsEpoch,
            endMsEpoch = endMsEpoch,
            onSuccess = onSuccess
        )
    }

    fun getAppsLaunchCount(): Map<String, Int> =
        trackerServiceConn.service?.getRestrictionManager?.getAppsLaunchCount ?: emptyMap()

    fun getShortsScreenTimeMs(): Long =
        SharedPrefsHelper.getSetShortsScreenTimeMs(context, null)

    fun getNativeCrashLogsJson(): String =
        SharedPrefsHelper.getCrashLogsArrayJsonString(context)

    fun clearNativeCrashLogs() {
        SharedPrefsHelper.clearCrashLogs(context)
    }

    fun updateAppRestrictions(appRestrictions: HashMap<String, AppRestriction>) {
        updateTrackerServiceRestrictions(appRestrictions, null)
    }

    fun updateAppRestrictionsJson(json: String) {
        updateAppRestrictions(JsonUtils.parseAppRestrictionsMap(json))
    }

    fun updateRestrictionGroups(restrictionGroups: HashMap<Int, RestrictionGroup>) {
        updateTrackerServiceRestrictions(null, restrictionGroups)
    }

    fun updateRestrictionGroupsJson(json: String) {
        updateRestrictionGroups(JsonUtils.parseRestrictionGroupsMap(json))
    }

    fun updateInternetBlockedApps(blockedApps: Set<String>) {
        if (vpnServiceConn.isActive) {
            vpnServiceConn.service?.updateBlockedApps(blockedApps)
        } else if (blockedApps.isNotEmpty() && getAndAskVpnPermission(false)) {
            vpnServiceConn.setOnConnectedCallback { service ->
                service.updateBlockedApps(blockedApps)
            }
            vpnServiceConn.startAndBind()
        }
    }

    fun updateWellBeingSettingsJson(json: String) {
        SharedPrefsHelper.getSetWellBeingSettings(context, json)
    }

    fun updateTamperProtectionJson(json: String) {
        SharedPrefsHelper.getSetTamperProtectionJson(context, json)
    }

    fun updateBedtimeScheduleJson(jsonBedtimeSettings: String) {
        val bedtimeSettings = BedtimeSchedule.fromJson(jsonBedtimeSettings)
        if (bedtimeSettings.isScheduleOn) {
            scheduleBedtimeRoutineTasks(context, jsonBedtimeSettings)
        } else {
            cancelBedtimeRoutineTasks(context)
            if (bedtimeSettings.shouldStartDnd) {
                NotificationHelper.toggleDnd(context, DndWakeLock.BEDTIME_MODE, false)
            }
        }
    }

    fun activateEmergencyPause(): Boolean {
        return if (!Utils.isServiceRunning(context, EmergencyPauseService::class.java)
            && Utils.isServiceRunning(context, MindfulTrackerService::class.java)
        ) {
            context.startService(
                Intent(context, EmergencyPauseService::class.java)
                    .setAction(ServiceBinder.ACTION_START_MINDFUL_SERVICE)
            )
            true
        } else {
            false
        }
    }

    fun updateFocusSession(focusSession: FocusSession) {
        if (focusServiceConn.isActive) {
            focusServiceConn.service?.updateFocusSession(focusSession)
        } else {
            focusServiceConn.setOnConnectedCallback { service ->
                service.startFocusSession(focusSession)
            }
            focusServiceConn.startAndBind()
        }
    }

    fun giveUpOrFinishFocusSession(isSessionSuccessful: Boolean) {
        if (focusServiceConn.isActive) {
            focusServiceConn.service?.giveUpOrStopFocusSession(isSessionSuccessful)
            focusServiceConn.unBindService()
        }
    }

    fun updateNotificationSettingsJson(settingsJson: String) {
        val settings = NotificationSettings.fromJson(settingsJson)

        if (notificationServiceConn.isActive) {
            notificationServiceConn.service?.updateNotificationSettings(settings)
        } else if (settings.batchedApps.isNotEmpty() || settings.storeNonBatchedToo) {
            notificationServiceConn.setOnConnectedCallback { service ->
                service.updateNotificationSettings(settings)
            }
            notificationServiceConn.bindService()
        }

        if (settings.schedules.isNotEmpty()) {
            scheduleNotificationBatchTask(context, settingsJson)
        } else {
            cancelNotificationBatchTask(context)
        }
    }

    fun getAndAskAccessibilityPermission(askToo: Boolean = false): Boolean =
        PermissionsHelper.getAndAskAccessibilityPermission(context, askToo)

    fun getAndAskAdminPermission(askToo: Boolean = false): Boolean =
        PermissionsHelper.getAndAskAdminPermission(context, askToo)

    fun getAndAskUsageAccessPermission(askToo: Boolean = false): Boolean =
        PermissionsHelper.getAndAskUsageAccessPermission(context, askToo)

    fun getAndAskIgnoreBatteryOptimizationPermission(askToo: Boolean = false): Boolean =
        PermissionsHelper.getAndAskIgnoreBatteryOptimizationPermission(context, askToo)

    fun getAndAskDisplayOverlayPermission(askToo: Boolean = false): Boolean =
        PermissionsHelper.getAndAskDisplayOverlayPermission(context, askToo)

    fun getAndAskExactAlarmPermission(askToo: Boolean = false): Boolean =
        PermissionsHelper.getAndAskExactAlarmPermission(context, askToo)

    fun getAndAskNotificationPermission(askToo: Boolean = false): Boolean =
        activity?.let { PermissionsHelper.getAndAskNotificationPermission(it, askToo) } ?: false

    fun getAndAskDndPermission(askToo: Boolean = false): Boolean =
        PermissionsHelper.getAndAskDndPermission(context, askToo)

    fun getAndAskNotificationAccessPermission(askToo: Boolean = false): Boolean =
        PermissionsHelper.getAndAskNotificationAccessPermission(context, askToo)

    fun getAndAskVpnPermission(askPermissionToo: Boolean = false): Boolean {
        val intent = VpnService.prepare(context)
        if (askPermissionToo && intent != null) {
            vpnPermLauncher?.launch(intent)
        }
        return intent == null
    }

    fun disableDeviceAdmin() = NewActivitiesLaunchHelper.disableDeviceAdmin(context)

    fun promptForQuickFocusTile(onResult: (Boolean) -> Unit) =
        NewActivitiesLaunchHelper.promptForQuickFocusTile(context, onResult)

    fun openAppWithPackage(packageName: String) =
        NewActivitiesLaunchHelper.openAppWithPackage(context, packageName)

    fun openAppWithNotificationThread(notification: Notification) {
        NewActivitiesLaunchHelper.openAppWithNotificationThread(
            context = context,
            notification = notification,
            pendingIntent = notificationServiceConn.service?.getPendingIntentForKey(notification.key),
        )
    }

    fun openAppSettingsForPackage(packageName: String) =
        NewActivitiesLaunchHelper.openSettingsForPackage(context, packageName)

    fun openDeviceDndSettings() = NewActivitiesLaunchHelper.openDeviceDndSettings(context)

    fun openAutoStartSettings(): Boolean = NewActivitiesLaunchHelper.openAutoStartSettings(context)

    fun restartApp() {
        activity?.let { NewActivitiesLaunchHelper.restartMindful(it) }
    }

    fun launchUrl(url: String) = NewActivitiesLaunchHelper.launchUrl(context, url)

    fun parseHostFromUrl(url: String): String = Utils.parseHostNameFromUrl(url) ?: ""

    private fun updateTrackerServiceRestrictions(
        appRestrictions: HashMap<String, AppRestriction>?,
        restrictionGroups: HashMap<Int, RestrictionGroup>?,
    ) {
        if (trackerServiceConn.isActive) {
            trackerServiceConn.service?.getRestrictionManager?.updateRestrictions(
                appRestrictions,
                restrictionGroups
            )
        } else if (appRestrictions?.isNotEmpty() == true || restrictionGroups?.isNotEmpty() == true) {
            trackerServiceConn.setOnConnectedCallback { service ->
                service.getRestrictionManager.updateRestrictions(
                    appRestrictions,
                    restrictionGroups
                )
            }
            trackerServiceConn.startAndBind()
        }
    }
}
