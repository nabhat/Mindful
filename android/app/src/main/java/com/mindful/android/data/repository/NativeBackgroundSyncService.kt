package com.mindful.android.data.repository

import android.content.Context
import com.mindful.android.MindfulCoreController
import com.mindful.android.core.MidnightRetentionPlanner
import com.mindful.android.core.RestrictionSyncPlanner
import com.mindful.android.data.local.MindfulDatabase
import com.mindful.android.data.local.dao.AppRestrictionDao
import com.mindful.android.data.local.dao.AppUsageDao
import com.mindful.android.data.local.dao.CrashLogDao
import com.mindful.android.data.local.dao.NotificationDao
import com.mindful.android.data.local.dao.RestrictionGroupDao
import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.AppUsageEntity
import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.local.entities.CrashLogEntity
import com.mindful.android.data.local.entities.MindfulSettingsEntity
import com.mindful.android.data.local.entities.NotificationSettingsEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.helpers.storage.SharedPrefsHelper
import com.mindful.android.helpers.usages.AppsUsageHelper
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.RestrictionGroup
import org.json.JSONArray
import java.util.TimeZone

interface NativeServiceSyncTarget {
    fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>)
    fun updateInternetBlockedApps(blockedApps: Set<String>)
    fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>)
    fun updateBedtimeScheduleJson(json: String)
    fun updateWellBeingSettingsJson(json: String)
    fun updateNotificationSettingsJson(json: String)
}

interface PendingCrashLogStore {
    fun readCrashLogsJson(): String
    fun clearCrashLogs()
}

class SharedPrefsCrashLogStore(
    private val context: Context,
) : PendingCrashLogStore {
    override fun readCrashLogsJson(): String =
        SharedPrefsHelper.getCrashLogsArrayJsonString(context)

    override fun clearCrashLogs() =
        SharedPrefsHelper.clearCrashLogs(context)
}

class MindfulControllerSyncTarget(
    private val controller: MindfulCoreController,
) : NativeServiceSyncTarget {
    override fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>) =
        controller.updateAppRestrictions(restrictions)

    override fun updateInternetBlockedApps(blockedApps: Set<String>) =
        controller.updateInternetBlockedApps(blockedApps)

    override fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>) =
        controller.updateRestrictionGroups(groups)

    override fun updateBedtimeScheduleJson(json: String) =
        controller.updateBedtimeScheduleJson(json)

    override fun updateWellBeingSettingsJson(json: String) =
        controller.updateWellBeingSettingsJson(json)

    override fun updateNotificationSettingsJson(json: String) =
        controller.updateNotificationSettingsJson(json)
}

/**
 * Coordinates startup service initialization and midnight retention/backup tasks using Room DAOs.
 */
class NativeBackgroundSyncService(
    private val appRestrictionDao: AppRestrictionDao,
    private val appUsageDao: AppUsageDao,
    private val restrictionGroupDao: RestrictionGroupDao,
    private val notificationDao: NotificationDao,
    private val crashLogDao: CrashLogDao,
    private val uniqueConfigDao: UniqueConfigDao,
    private val pendingCrashLogStore: PendingCrashLogStore,
) {
    constructor(context: Context, database: MindfulDatabase) : this(
        appRestrictionDao = database.appRestrictionDao(),
        appUsageDao = database.appUsageDao(),
        restrictionGroupDao = database.restrictionGroupDao(),
        notificationDao = database.notificationDao(),
        crashLogDao = database.crashLogDao(),
        uniqueConfigDao = database.uniqueConfigDao(),
        pendingCrashLogStore = SharedPrefsCrashLogStore(context),
    )

    fun syncOnBootOrUpdate(target: NativeServiceSyncTarget) {
        val restrictionRecords = appRestrictionDao.fetchAll().map { it.toSyncRecord() }
        val partitioned = RestrictionSyncPlanner.partitionRestrictions(restrictionRecords)

        val activeMap = HashMap<String, AppRestriction>()
        partitioned.activeRestrictions.forEach { activeMap[it.appPackage] = it }
        target.updateAppRestrictions(activeMap)
        target.updateInternetBlockedApps(partitioned.internetBlockedPackages.toSet())

        val groupsMap = HashMap<Int, RestrictionGroup>()
        restrictionGroupDao.fetchAll().forEach { group ->
            groupsMap[group.id] = group.toModel()
        }
        target.updateRestrictionGroups(groupsMap)

        val bedtime = uniqueConfigDao.loadBedtimeSchedule() ?: BedtimeScheduleEntity()
        target.updateBedtimeScheduleJson(bedtime.toServiceJson())

        val wellbeing = uniqueConfigDao.loadWellbeing() ?: WellbeingEntity()
        target.updateWellBeingSettingsJson(wellbeing.toServiceJson())

        val notificationSettings = uniqueConfigDao.loadNotificationSettings() ?: NotificationSettingsEntity()
        target.updateNotificationSettingsJson(notificationSettings.toServiceJson())
    }

    fun runMidnightReset(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        usageFetcher: (startMs: Long, endMs: Long) -> List<Map<String, Any>>,
    ) {
        importPendingCrashLogs()

        val settings = uniqueConfigDao.loadMindfulSettings() ?: MindfulSettingsEntity()
        val notificationSettings = uniqueConfigDao.loadNotificationSettings() ?: NotificationSettingsEntity()

        val window = MidnightRetentionPlanner.computeWindow(
            nowMs = nowMs,
            timeZone = timeZone,
            usageHistoryWeeks = settings.usageHistoryWeeks,
            notificationHistoryWeeks = notificationSettings.notificationHistoryWeeks,
        )

        notificationDao.deleteBefore(window.notificationDeleteBeforeSec * 1000L)
        appUsageDao.deleteBefore(window.usageDeleteBeforeMs)

        val rawUsages = usageFetcher(window.yesterdayStartMs, window.todayStartMs)
        val entities = rawUsages.mapNotNull { entry ->
            val pkg = entry[AppsUsageHelper.KEY_PACKAGE_NAME] as? String ?: return@mapNotNull null
            val screenTimeSec = (entry[AppsUsageHelper.KEY_SCREEN_TIME] as? Number)?.toInt() ?: 0
            val mobileDataKb = (entry[AppsUsageHelper.KEY_MOBILE_DATA] as? Number)?.toInt() ?: 0
            val wifiDataKb = (entry[AppsUsageHelper.KEY_WIFI_DATA] as? Number)?.toInt() ?: 0
            AppUsageEntity(
                packageName = pkg,
                dateMs = window.yesterdayStartMs,
                screenTimeSec = screenTimeSec,
                mobileDataKb = mobileDataKb,
                wifiDataKb = wifiDataKb,
            )
        }
        if (entities.isNotEmpty()) {
            appUsageDao.upsertAll(entities)
        }
    }

    private fun importPendingCrashLogs() {
        val rawJson = pendingCrashLogStore.readCrashLogsJson()
        val parsed = runCatching { JSONArray(rawJson) }.getOrNull() ?: return
        if (parsed.length() == 0) return

        val logs = (0 until parsed.length()).mapNotNull { idx ->
            val obj = parsed.optJSONObject(idx) ?: return@mapNotNull null
            CrashLogEntity(
                appVersion = obj.optString("appVersion", ""),
                timeStampMs = obj.optLong("timeStamp", 0L),
                error = obj.optString("error", ""),
                stackTrace = obj.optString("stackTrace", ""),
            )
        }
        if (logs.isNotEmpty()) {
            crashLogDao.insertAll(logs)
            pendingCrashLogStore.clearCrashLogs()
        }
    }
}
