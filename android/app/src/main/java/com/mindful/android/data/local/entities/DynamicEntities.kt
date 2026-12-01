package com.mindful.android.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mindful.android.core.RestrictionSyncRecord
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.ReminderType
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.Notification
import com.mindful.android.models.RestrictionGroup

@Entity(tableName = "app_restriction_table")
data class AppRestrictionEntity(
    @PrimaryKey
    val appPackage: String,
    val timerSec: Int = 0,
    val launchLimit: Int = 0,
    val activePeriodStart: Int = 0,
    val activePeriodEnd: Int = 0,
    val periodDurationInMins: Int = 0,
    val associatedGroupId: Int? = null,
    val canAccessInternet: Boolean = true,
    val reminderType: ReminderType = ReminderType.TOAST,
    val hardBlockUntilMs: Long = 0L,
) {
    fun toModel(): AppRestriction = AppRestriction(
        appPackage = appPackage,
        timerSec = timerSec,
        launchLimit = launchLimit,
        activePeriodStart = activePeriodStart,
        activePeriodEnd = activePeriodEnd,
        reminderType = reminderType,
        associatedGroupId = associatedGroupId,
        hardBlockUntilMs = hardBlockUntilMs,
    )

    fun toSyncRecord(): RestrictionSyncRecord = RestrictionSyncRecord(
        restriction = toModel(),
        periodDurationInMins = periodDurationInMins,
        canAccessInternet = canAccessInternet,
    )
}

@Entity(
    tableName = "app_usage_table",
    primaryKeys = ["packageName", "dateMs"],
)
data class AppUsageEntity(
    val packageName: String,
    val dateMs: Long = 0L,
    val screenTimeSec: Int = 0,
    val mobileDataKb: Int = 0,
    val wifiDataKb: Int = 0,
)

@Entity(tableName = "restriction_groups_table")
data class RestrictionGroupEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val groupName: String = "Social",
    val timerSec: Int = 0,
    val activePeriodStart: Int = 0,
    val activePeriodEnd: Int = 0,
    val periodDurationInMins: Int = 0,
    val distractingApps: List<String> = emptyList(),
) {
    fun toModel(): RestrictionGroup = RestrictionGroup(
        id = id,
        groupName = groupName,
        timerSec = timerSec,
        activePeriodStart = activePeriodStart,
        activePeriodEnd = activePeriodEnd,
        distractingApps = distractingApps.toSet(),
    )
}

@Entity(tableName = "notifications_table")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val key: String = "",
    val packageName: String = "",
    val timeStampMs: Long = 0L,
    val title: String = "",
    val content: String = "",
    val category: String = "",
    val isRead: Boolean = false,
) {
    fun toModel(): Notification = Notification(
        id = if (id > 0) id else null,
        key = key,
        packageName = packageName,
        timeStamp = timeStampMs,
        title = title,
        content = content,
        category = category,
        isRead = isRead,
    )

    companion object {
        fun fromModel(model: Notification): NotificationEntity = NotificationEntity(
            id = model.id ?: 0,
            key = model.key,
            packageName = model.packageName,
            timeStampMs = model.timeStamp,
            title = model.title,
            content = model.content,
            category = model.category,
            isRead = model.isRead,
        )
    }
}

@Entity(tableName = "focus_profile_table")
data class FocusProfileEntity(
    @PrimaryKey
    val sessionType: SessionType,
    val sessionDurationSec: Int = 0,
    val enforceSession: Boolean = false,
    val shouldStartDnd: Boolean = false,
    val distractingApps: List<String> = emptyList(),
)

@Entity(tableName = "focus_sessions_table")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val type: SessionType = SessionType.STUDY,
    val state: SessionState = SessionState.ACTIVE,
    val startDateTimeMs: Long = 0L,
    val durationSecs: Int = 0,
    val reflection: String = "",
)

@Entity(tableName = "crash_logs_table")
data class CrashLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val appVersion: String = "",
    val timeStampMs: Long = 0L,
    val error: String = "",
    val stackTrace: String = "",
)
