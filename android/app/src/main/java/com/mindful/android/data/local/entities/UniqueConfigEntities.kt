package com.mindful.android.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.RecapType
import com.mindful.android.enums.SessionType
import com.mindful.android.models.NotificationSchedule
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "mindful_settings_table")
data class MindfulSettingsEntity(
    @PrimaryKey
    val id: Int = 0,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentColor: String = "Sky",
    val username: String = "Achiever",
    val localeCode: String = "en",
    val useAmoledDark: Boolean = false,
    val useDynamicColors: Boolean = false,
    val defaultHomeTab: DefaultHomeTab = DefaultHomeTab.DASHBOARD,
    val usageHistoryWeeks: Int = 4,
    val leftEmergencyPasses: Int = 3,
    val lastEmergencyUsedMs: Long = 0L,
    val isOnboardingDone: Boolean = false,
    val appVersion: String = "",
)

@Entity(tableName = "parental_controls_table")
data class ParentalControlsEntity(
    @PrimaryKey
    val id: Int = 0,
    val protectedAccess: Boolean = false,
    val uninstallWindowTime: Int = 0,
    val isInvincibleModeOn: Boolean = false,
    val invincibleWindowTime: Int = 0,
    val includeAppsTimer: Boolean = true,
    val includeAppsLaunchLimit: Boolean = false,
    val includeAppsActivePeriod: Boolean = false,
    val includeGroupsTimer: Boolean = false,
    val includeGroupsActivePeriod: Boolean = false,
    val includeShortsTimer: Boolean = false,
    val includeBedtimeSchedule: Boolean = false,
    val blockUninstallInSettings: Boolean = false,
    val hardLockedSettings: Map<String, Long> = emptyMap(),
)

@Entity(tableName = "bedtime_schedule_table")
data class BedtimeScheduleEntity(
    @PrimaryKey
    val id: Int = 0,
    val scheduleStartTime: Int = 0,
    val scheduleEndTime: Int = 0,
    val scheduleDurationInMins: Int = 0,
    val scheduleDays: List<Boolean> = listOf(true, true, true, true, true, false, false),
    val isScheduleOn: Boolean = false,
    val shouldStartDnd: Boolean = false,
    val distractingApps: List<String> = emptyList(),
) {
    fun toServiceJson(): String = JSONObject().apply {
        put("isScheduleOn", isScheduleOn)
        put("shouldStartDnd", shouldStartDnd)
        put("scheduleStartTime", scheduleStartTime)
        put("scheduleDurationInMins", scheduleDurationInMins)
        put("scheduleDays", JSONArray(scheduleDays))
        put("distractingApps", JSONArray(distractingApps))
    }.toString()
}

@Entity(tableName = "focus_mode_table")
data class FocusModeEntity(
    @PrimaryKey
    val id: Int = 0,
    val sessionType: SessionType = SessionType.STUDY,
    val longestStreak: Int = 0,
    val currentStreak: Int = 0,
    val lastTimeStreakUpdatedMs: Long = 0L,
)

@Entity(tableName = "wellbeing_table")
data class WellbeingEntity(
    @PrimaryKey
    val id: Int = 0,
    val allowedShortsTimeSec: Int = 30 * 60,
    val blockedFeatures: List<PlatformFeatures> = emptyList(),
    val blockNsfwSites: Boolean = false,
    val blockedWebsites: List<String> = emptyList(),
    val nsfwWebsites: List<String> = emptyList(),
    val siteHardBlockUntilMs: Map<String, Long> = emptyMap(),
    val nsfwHardBlockUntilMs: Long = 0L,
) {
    fun toServiceJson(): String = JSONObject().apply {
        put("allowedShortsTimeSec", allowedShortsTimeSec)
        put("blockedFeatures", JSONArray(blockedFeatures.map { it.toWireName() }))
        put("blockNsfwSites", blockNsfwSites)
        put("blockedWebsites", JSONArray(blockedWebsites))
        put("nsfwWebsites", JSONArray(nsfwWebsites))
    }.toString()

    private fun PlatformFeatures.toWireName(): String = when (this) {
        PlatformFeatures.INSTAGRAM_REELS -> "instagramReels"
        PlatformFeatures.INSTAGRAM_EXPLORE -> "instagramExplore"
        PlatformFeatures.SNAPCHAT_SPOTLIGHT -> "snapchatSpotlight"
        PlatformFeatures.SNAPCHAT_DISCOVER -> "snapchatDiscover"
        PlatformFeatures.FACEBOOK_REELS -> "facebookReels"
        PlatformFeatures.REDDIT_SHORTS -> "redditShorts"
        PlatformFeatures.YOUTUBE_SHORTS -> "youtubeShorts"
    }
}

@Entity(tableName = "shared_unique_data_table")
data class SharedUniqueDataEntity(
    @PrimaryKey
    val id: Int = 0,
    val excludedApps: List<String> = emptyList(),
)

@Entity(tableName = "notification_settings_table")
data class NotificationSettingsEntity(
    @PrimaryKey
    val id: Int = 0,
    val recapType: RecapType = RecapType.SUMMERY_ONLY,
    val notificationHistoryWeeks: Int = 2,
    val storeNonBatchedToo: Boolean = false,
    val batchedApps: List<String> = emptyList(),
    val schedules: List<NotificationSchedule> = defaultSchedules(),
) {
    fun toServiceJson(): String {
        val scheduleItems = schedules.map {
            JSONObject().apply {
                put("label", it.label)
                put("time", it.todMinutes)
                put("isActive", it.isActive)
            }.toString()
        }
        return JSONObject().apply {
            put("recapType", recapType.ordinal)
            put("storeNonBatchedToo", storeNonBatchedToo)
            put("batchedApps", JSONArray(batchedApps))
            put("schedules", JSONArray(scheduleItems).toString())
        }.toString()
    }

    companion object {
        fun defaultSchedules(): List<NotificationSchedule> = listOf(
            NotificationSchedule(label = "Morning", todMinutes = 480, isActive = false),
            NotificationSchedule(label = "Afternoon", todMinutes = 720, isActive = false),
            NotificationSchedule(label = "Evening", todMinutes = 960, isActive = false),
            NotificationSchedule(label = "Night", todMinutes = 1260, isActive = false),
        )
    }
}
