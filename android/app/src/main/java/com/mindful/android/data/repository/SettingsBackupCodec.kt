package com.mindful.android.data.repository

import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.local.entities.CrashLogEntity
import com.mindful.android.data.local.entities.MindfulSettingsEntity
import com.mindful.android.data.local.entities.NotificationSettingsEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.data.local.entities.SharedUniqueDataEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.RecapType
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.NotificationSchedule
import org.json.JSONArray
import org.json.JSONObject

data class MindfulBackupSnapshot(
    val settings: MindfulSettingsEntity,
    val controls: ParentalControlsEntity,
    val bedtime: BedtimeScheduleEntity,
    val wellbeing: WellbeingEntity,
    val notificationSettings: NotificationSettingsEntity,
    val sharedData: SharedUniqueDataEntity,
    val appRestrictions: List<AppRestrictionEntity>,
    val restrictionGroups: List<RestrictionGroupEntity>,
)

/**
 * Serializes and validates full Mindful configuration snapshots and crash log reports as JSON.
 */
object SettingsBackupCodec {
    private const val BACKUP_FORMAT_VERSION = 1

    fun encodeBackup(
        settings: MindfulSettingsEntity,
        controls: ParentalControlsEntity,
        bedtime: BedtimeScheduleEntity,
        wellbeing: WellbeingEntity,
        notificationSettings: NotificationSettingsEntity,
        sharedData: SharedUniqueDataEntity,
        appRestrictions: List<AppRestrictionEntity>,
        restrictionGroups: List<RestrictionGroupEntity>,
    ): String {
        val root = JSONObject().apply {
            put("version", BACKUP_FORMAT_VERSION)
            put("mindfulSettings", JSONObject().apply {
                put("themeMode", settings.themeMode.name)
                put("accentColor", settings.accentColor)
                put("username", settings.username)
                put("localeCode", settings.localeCode)
                put("useAmoledDark", settings.useAmoledDark)
                put("useDynamicColors", settings.useDynamicColors)
                put("defaultHomeTab", settings.defaultHomeTab.name)
                put("usageHistoryWeeks", settings.usageHistoryWeeks)
                put("leftEmergencyPasses", settings.leftEmergencyPasses)
                put("lastEmergencyUsedMs", settings.lastEmergencyUsedMs)
                put("isOnboardingDone", settings.isOnboardingDone)
                put("appVersion", settings.appVersion)
            })
            put("parentalControls", JSONObject().apply {
                put("protectedAccess", controls.protectedAccess)
                put("uninstallWindowTime", controls.uninstallWindowTime)
                put("isInvincibleModeOn", controls.isInvincibleModeOn)
                put("invincibleWindowTime", controls.invincibleWindowTime)
                put("includeAppsTimer", controls.includeAppsTimer)
                put("includeAppsLaunchLimit", controls.includeAppsLaunchLimit)
                put("includeAppsActivePeriod", controls.includeAppsActivePeriod)
                put("includeGroupsTimer", controls.includeGroupsTimer)
                put("includeGroupsActivePeriod", controls.includeGroupsActivePeriod)
                put("includeShortsTimer", controls.includeShortsTimer)
                put("includeBedtimeSchedule", controls.includeBedtimeSchedule)
                put("blockUninstallInSettings", controls.blockUninstallInSettings)
                put("hardLockedSettings", encodeLongMap(controls.hardLockedSettings))
            })
            put("bedtimeSchedule", JSONObject().apply {
                put("scheduleStartTime", bedtime.scheduleStartTime)
                put("scheduleEndTime", bedtime.scheduleEndTime)
                put("scheduleDurationInMins", bedtime.scheduleDurationInMins)
                put("scheduleDays", JSONArray(bedtime.scheduleDays))
                put("isScheduleOn", bedtime.isScheduleOn)
                put("shouldStartDnd", bedtime.shouldStartDnd)
                put("distractingApps", JSONArray(bedtime.distractingApps))
            })
            put("wellbeing", JSONObject().apply {
                put("allowedShortsTimeSec", wellbeing.allowedShortsTimeSec)
                put("blockedFeatures", JSONArray(wellbeing.blockedFeatures.map { it.name }))
                put("blockNsfwSites", wellbeing.blockNsfwSites)
                put("blockedWebsites", JSONArray(wellbeing.blockedWebsites))
                put("nsfwWebsites", JSONArray(wellbeing.nsfwWebsites))
                put("siteHardBlockUntilMs", encodeLongMap(wellbeing.siteHardBlockUntilMs))
                put("nsfwHardBlockUntilMs", wellbeing.nsfwHardBlockUntilMs)
            })
            put("notificationSettings", JSONObject().apply {
                put("recapType", notificationSettings.recapType.name)
                put("notificationHistoryWeeks", notificationSettings.notificationHistoryWeeks)
                put("storeNonBatchedToo", notificationSettings.storeNonBatchedToo)
                put("batchedApps", JSONArray(notificationSettings.batchedApps))
                put("schedules", JSONArray().apply {
                    notificationSettings.schedules.forEach { schedule ->
                        put(
                            JSONObject().apply {
                                put("label", schedule.label)
                                put("todMinutes", schedule.todMinutes)
                                put("isActive", schedule.isActive)
                            },
                        )
                    }
                })
            })
            put("sharedUniqueData", JSONObject().apply {
                put("excludedApps", JSONArray(sharedData.excludedApps))
            })
            put("appRestrictions", JSONArray().apply {
                appRestrictions.forEach { r ->
                    put(
                        JSONObject().apply {
                            put("appPackage", r.appPackage)
                            put("timerSec", r.timerSec)
                            put("launchLimit", r.launchLimit)
                            put("activePeriodStart", r.activePeriodStart)
                            put("activePeriodEnd", r.activePeriodEnd)
                            put("periodDurationInMins", r.periodDurationInMins)
                            if (r.associatedGroupId != null) {
                                put("associatedGroupId", r.associatedGroupId)
                            }
                            put("canAccessInternet", r.canAccessInternet)
                            put("reminderType", r.reminderType.name)
                            put("hardBlockUntilMs", r.hardBlockUntilMs)
                        },
                    )
                }
            })
            put("restrictionGroups", JSONArray().apply {
                restrictionGroups.forEach { g ->
                    put(
                        JSONObject().apply {
                            put("id", g.id)
                            put("groupName", g.groupName)
                            put("timerSec", g.timerSec)
                            put("activePeriodStart", g.activePeriodStart)
                            put("activePeriodEnd", g.activePeriodEnd)
                            put("periodDurationInMins", g.periodDurationInMins)
                            put("distractingApps", JSONArray(g.distractingApps))
                        },
                    )
                }
            })
        }
        return root.toString(2)
    }

    fun decodeBackup(json: String): MindfulBackupSnapshot {
        val root = runCatching { JSONObject(json) }
            .getOrElse { throw IllegalArgumentException("Invalid backup JSON format.", it) }
        val version = root.optInt("version", -1)
        if (version <= 0 || !root.has("mindfulSettings")) {
            throw IllegalArgumentException("Unrecognized Mindful backup schema.")
        }

        val sObj = root.getJSONObject("mindfulSettings")
        val settings = MindfulSettingsEntity(
            themeMode = parseEnum(sObj.optString("themeMode"), AppThemeMode.SYSTEM),
            accentColor = sObj.optString("accentColor", "Indigo"),
            username = sObj.optString("username", "Achiever"),
            localeCode = sObj.optString("localeCode", "en"),
            useAmoledDark = sObj.optBoolean("useAmoledDark", false),
            useDynamicColors = sObj.optBoolean("useDynamicColors", false),
            defaultHomeTab = parseEnum(sObj.optString("defaultHomeTab"), DefaultHomeTab.DASHBOARD),
            usageHistoryWeeks = sObj.optInt("usageHistoryWeeks", 4).coerceAtLeast(1),
            leftEmergencyPasses = sObj.optInt("leftEmergencyPasses", 3),
            lastEmergencyUsedMs = sObj.optLong("lastEmergencyUsedMs", 0L),
            isOnboardingDone = sObj.optBoolean("isOnboardingDone", false),
            appVersion = sObj.optString("appVersion", ""),
        )

        val cObj = root.optJSONObject("parentalControls") ?: JSONObject()
        val controls = ParentalControlsEntity(
            protectedAccess = cObj.optBoolean("protectedAccess", false),
            uninstallWindowTime = cObj.optInt("uninstallWindowTime", 0),
            isInvincibleModeOn = cObj.optBoolean("isInvincibleModeOn", false),
            invincibleWindowTime = cObj.optInt("invincibleWindowTime", 0),
            includeAppsTimer = cObj.optBoolean("includeAppsTimer", true),
            includeAppsLaunchLimit = cObj.optBoolean("includeAppsLaunchLimit", false),
            includeAppsActivePeriod = cObj.optBoolean("includeAppsActivePeriod", false),
            includeGroupsTimer = cObj.optBoolean("includeGroupsTimer", false),
            includeGroupsActivePeriod = cObj.optBoolean("includeGroupsActivePeriod", false),
            includeShortsTimer = cObj.optBoolean("includeShortsTimer", false),
            includeBedtimeSchedule = cObj.optBoolean("includeBedtimeSchedule", false),
            blockUninstallInSettings = cObj.optBoolean("blockUninstallInSettings", false),
            hardLockedSettings = parseLongMap(cObj.optJSONObject("hardLockedSettings")),
        )

        val bObj = root.optJSONObject("bedtimeSchedule") ?: JSONObject()
        val daysArr = bObj.optJSONArray("scheduleDays")
        val scheduleDays = if (daysArr != null && daysArr.length() == 7) {
            List(7) { daysArr.optBoolean(it, false) }
        } else {
            BedtimeScheduleEntity().scheduleDays
        }
        val bedtime = BedtimeScheduleEntity(
            scheduleStartTime = bObj.optInt("scheduleStartTime", 0),
            scheduleEndTime = bObj.optInt("scheduleEndTime", 0),
            scheduleDurationInMins = bObj.optInt("scheduleDurationInMins", 0),
            scheduleDays = scheduleDays,
            isScheduleOn = bObj.optBoolean("isScheduleOn", false),
            shouldStartDnd = bObj.optBoolean("shouldStartDnd", false),
            distractingApps = parseStringList(bObj.optJSONArray("distractingApps")),
        )

        val wObj = root.optJSONObject("wellbeing") ?: JSONObject()
        val wellbeing = WellbeingEntity(
            allowedShortsTimeSec = wObj.optInt("allowedShortsTimeSec", 30 * 60),
            blockedFeatures = parseStringList(wObj.optJSONArray("blockedFeatures")).mapNotNull { name ->
                runCatching { PlatformFeatures.valueOf(name) }.getOrNull()
            },
            blockNsfwSites = wObj.optBoolean("blockNsfwSites", false),
            blockedWebsites = parseStringList(wObj.optJSONArray("blockedWebsites")),
            nsfwWebsites = parseStringList(wObj.optJSONArray("nsfwWebsites")),
            siteHardBlockUntilMs = parseLongMap(wObj.optJSONObject("siteHardBlockUntilMs")),
            nsfwHardBlockUntilMs = wObj.optLong("nsfwHardBlockUntilMs", 0L),
        )

        val nObj = root.optJSONObject("notificationSettings") ?: JSONObject()
        val schedulesArr = nObj.optJSONArray("schedules")
        val schedules = if (schedulesArr != null) {
            (0 until schedulesArr.length()).mapNotNull { idx ->
                val obj = schedulesArr.optJSONObject(idx) ?: return@mapNotNull null
                NotificationSchedule(
                    label = obj.optString("label", ""),
                    todMinutes = obj.optInt("todMinutes", 0),
                    isActive = obj.optBoolean("isActive", false),
                )
            }
        } else {
            NotificationSettingsEntity.defaultSchedules()
        }
        val notificationSettings = NotificationSettingsEntity(
            recapType = parseEnum(nObj.optString("recapType"), RecapType.SUMMERY_ONLY),
            notificationHistoryWeeks = nObj.optInt("notificationHistoryWeeks", 2).coerceAtLeast(1),
            storeNonBatchedToo = nObj.optBoolean("storeNonBatchedToo", false),
            batchedApps = parseStringList(nObj.optJSONArray("batchedApps")),
            schedules = schedules,
        )

        val uObj = root.optJSONObject("sharedUniqueData") ?: JSONObject()
        val sharedData = SharedUniqueDataEntity(
            excludedApps = parseStringList(uObj.optJSONArray("excludedApps")),
        )

        val rArr = root.optJSONArray("appRestrictions") ?: JSONArray()
        val appRestrictions = (0 until rArr.length()).mapNotNull { idx ->
            val obj = rArr.optJSONObject(idx) ?: return@mapNotNull null
            val pkg = obj.optString("appPackage", "")
            if (pkg.isBlank()) return@mapNotNull null
            AppRestrictionEntity(
                appPackage = pkg,
                timerSec = obj.optInt("timerSec", 0),
                launchLimit = obj.optInt("launchLimit", 0),
                activePeriodStart = obj.optInt("activePeriodStart", 0),
                activePeriodEnd = obj.optInt("activePeriodEnd", 0),
                periodDurationInMins = obj.optInt("periodDurationInMins", 0),
                associatedGroupId = if (obj.has("associatedGroupId") && !obj.isNull("associatedGroupId")) {
                    obj.optInt("associatedGroupId")
                } else {
                    null
                },
                canAccessInternet = obj.optBoolean("canAccessInternet", true),
                reminderType = parseEnum(obj.optString("reminderType"), ReminderType.TOAST),
                hardBlockUntilMs = obj.optLong("hardBlockUntilMs", 0L),
            )
        }

        val gArr = root.optJSONArray("restrictionGroups") ?: JSONArray()
        val restrictionGroups = (0 until gArr.length()).mapNotNull { idx ->
            val obj = gArr.optJSONObject(idx) ?: return@mapNotNull null
            RestrictionGroupEntity(
                id = obj.optInt("id", 0),
                groupName = obj.optString("groupName", "Social"),
                timerSec = obj.optInt("timerSec", 0),
                activePeriodStart = obj.optInt("activePeriodStart", 0),
                activePeriodEnd = obj.optInt("activePeriodEnd", 0),
                periodDurationInMins = obj.optInt("periodDurationInMins", 0),
                distractingApps = parseStringList(obj.optJSONArray("distractingApps")),
            )
        }

        return MindfulBackupSnapshot(
            settings = settings,
            controls = controls,
            bedtime = bedtime,
            wellbeing = wellbeing,
            notificationSettings = notificationSettings,
            sharedData = sharedData,
            appRestrictions = appRestrictions,
            restrictionGroups = restrictionGroups,
        )
    }

    fun encodeCrashLogsExport(
        deviceInfo: Map<String, Any>,
        logs: List<CrashLogEntity>,
    ): String {
        val deviceObj = JSONObject().apply {
            deviceInfo.forEach { (k, v) -> put(k, v.toString()) }
        }
        val logsArr = JSONArray().apply {
            logs.forEach { log ->
                put(
                    JSONObject().apply {
                        put("appVersion", log.appVersion)
                        put("timeStampMs", log.timeStampMs)
                        put("error", log.error)
                        put("stackTrace", log.stackTrace)
                    },
                )
            }
        }
        return JSONObject().apply {
            put("deviceInfo", deviceObj)
            put("crashLogs", logsArr)
        }.toString(2)
    }

    private fun parseStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).map { array.optString(it, "") }.filter { it.isNotEmpty() }
    }

    private fun encodeLongMap(map: Map<String, Long>): JSONObject =
        JSONObject().apply {
            map.forEach { (k, v) -> put(k, v) }
        }

    private fun parseLongMap(obj: JSONObject?): Map<String, Long> {
        if (obj == null) return emptyMap()
        val result = LinkedHashMap<String, Long>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.optLong(key, 0L)
            if (value > 0L) result[key] = value
        }
        return result
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String, fallback: T): T =
        runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
}
