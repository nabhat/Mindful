package com.mindful.android.data.local

import androidx.room.TypeConverter
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.RecapType
import com.mindful.android.enums.ReminderType
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.NotificationSchedule
import org.json.JSONArray
import org.json.JSONObject

/**
 * Room [TypeConverter] definitions for Mindful's persisted lists and enums.
 */
class MindfulTypeConverters {

    @TypeConverter
    fun fromStringList(value: List<String>?): String =
        JSONArray(value.orEmpty()).toString()

    @TypeConverter
    fun toStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { idx -> array.optString(idx, "") }.filter { it.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromBooleanList(value: List<Boolean>?): String =
        JSONArray(value.orEmpty()).toString()

    @TypeConverter
    fun toBooleanList(raw: String?): List<Boolean> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { idx -> array.optBoolean(idx, false) }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromPlatformFeaturesList(value: List<PlatformFeatures>?): String =
        JSONArray(value.orEmpty().map { it.name }).toString()

    @TypeConverter
    fun toPlatformFeaturesList(raw: String?): List<PlatformFeatures> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { idx -> array.optString(idx, "") }
                .mapNotNull { name -> PlatformFeatures.entries.firstOrNull { it.name == name } }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromNotificationScheduleList(value: List<NotificationSchedule>?): String {
        val array = JSONArray()
        value.orEmpty().forEach { schedule ->
            array.put(
                JSONObject().apply {
                    put("label", schedule.label)
                    put("time", schedule.todMinutes)
                    put("isActive", schedule.isActive)
                }
            )
        }
        return array.toString()
    }

    @TypeConverter
    fun toNotificationScheduleList(raw: String?): List<NotificationSchedule> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { idx ->
                val obj = array.getJSONObject(idx)
                NotificationSchedule(
                    label = obj.optString("label", ""),
                    todMinutes = obj.optInt("time", 0),
                    isActive = obj.optBoolean("isActive", false),
                )
            }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromReminderType(value: ReminderType): String = value.name

    @TypeConverter
    fun toReminderType(raw: String): ReminderType =
        ReminderType.entries.firstOrNull { it.name == raw } ?: ReminderType.TOAST

    @TypeConverter
    fun fromSessionType(value: SessionType): Int = value.ordinal

    @TypeConverter
    fun toSessionType(ordinal: Int): SessionType =
        SessionType.entries.getOrElse(ordinal) { SessionType.STUDY }

    @TypeConverter
    fun fromSessionState(value: SessionState): Int = value.ordinal

    @TypeConverter
    fun toSessionState(ordinal: Int): SessionState =
        SessionState.entries.getOrElse(ordinal) { SessionState.ACTIVE }

    @TypeConverter
    fun fromAppThemeMode(value: AppThemeMode): Int = value.ordinal

    @TypeConverter
    fun toAppThemeMode(ordinal: Int): AppThemeMode =
        AppThemeMode.entries.getOrElse(ordinal) { AppThemeMode.SYSTEM }

    @TypeConverter
    fun fromDefaultHomeTab(value: DefaultHomeTab): Int = value.ordinal

    @TypeConverter
    fun toDefaultHomeTab(ordinal: Int): DefaultHomeTab =
        DefaultHomeTab.entries.getOrElse(ordinal) { DefaultHomeTab.DASHBOARD }

    @TypeConverter
    fun fromRecapType(value: RecapType): Int = value.ordinal

    @TypeConverter
    fun toRecapType(ordinal: Int): RecapType =
        RecapType.entries.getOrElse(ordinal) { RecapType.SUMMERY_ONLY }

    @TypeConverter
    fun fromStringLongMap(value: Map<String, Long>?): String {
        val obj = JSONObject()
        value.orEmpty().forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    @TypeConverter
    fun toStringLongMap(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optLong(key, 0L)
                if (value > 0L) result[key] = value
            }
            result
        }.getOrDefault(emptyMap())
    }
}
