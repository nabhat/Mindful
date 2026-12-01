package com.mindful.android.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.AppUsageEntity
import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.local.entities.CrashLogEntity
import com.mindful.android.data.local.entities.FocusModeEntity
import com.mindful.android.data.local.entities.FocusProfileEntity
import com.mindful.android.data.local.entities.FocusSessionEntity
import com.mindful.android.data.local.entities.MindfulSettingsEntity
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.data.local.entities.NotificationSettingsEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.data.local.entities.SharedUniqueDataEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType

@Dao
interface AppRestrictionDao {
    @Query("SELECT * FROM app_restriction_table")
    fun fetchAll(): List<AppRestrictionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsert(restriction: AppRestrictionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertAll(restrictions: List<AppRestrictionEntity>)

    @Query("DELETE FROM app_restriction_table")
    fun clearAll()
}

@Dao
interface AppUsageDao {
    @Query("SELECT * FROM app_usage_table WHERE dateMs = :dateMs")
    fun fetchByDate(dateMs: Long): List<AppUsageEntity>

    @Query("SELECT * FROM app_usage_table WHERE dateMs BETWEEN :startMs AND :endMs")
    fun fetchInRange(startMs: Long, endMs: Long): List<AppUsageEntity>

    @Query("SELECT * FROM app_usage_table WHERE packageName = :packageName AND dateMs BETWEEN :startMs AND :endMs")
    fun fetchForPackageInRange(packageName: String, startMs: Long, endMs: Long): List<AppUsageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertAll(usages: List<AppUsageEntity>)

    @Query("DELETE FROM app_usage_table WHERE dateMs < :cutoffMs")
    fun deleteBefore(cutoffMs: Long)
}

@Dao
interface RestrictionGroupDao {
    @Query("SELECT * FROM restriction_groups_table")
    fun fetchAll(): List<RestrictionGroupEntity>

    @Query("SELECT * FROM restriction_groups_table WHERE id = :id")
    fun fetchById(id: Int): RestrictionGroupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(group: RestrictionGroupEntity): Long

    @Update
    fun update(group: RestrictionGroupEntity)

    @Query("DELETE FROM restriction_groups_table WHERE id = :id")
    fun deleteById(id: Int): Int

    @Query("DELETE FROM restriction_groups_table")
    fun clearAll()
}

@Dao
interface NotificationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(notifications: List<NotificationEntity>)

    @Query("SELECT * FROM notifications_table WHERE isRead = 0 AND timeStampMs >= :sinceMs ORDER BY timeStampMs DESC")
    fun fetchUnreadSince(sinceMs: Long): List<NotificationEntity>

    @Query("SELECT * FROM notifications_table WHERE timeStampMs BETWEEN :startMs AND :endMs ORDER BY timeStampMs DESC, isRead DESC")
    fun fetchInRange(startMs: Long, endMs: Long): List<NotificationEntity>

    @Query("SELECT * FROM notifications_table WHERE LOWER(title) LIKE '%' || LOWER(:query) || '%' OR LOWER(content) LIKE '%' || LOWER(:query) || '%'")
    fun search(query: String): List<NotificationEntity>

    @Query("UPDATE notifications_table SET isRead = 1 WHERE id IN (:ids)")
    fun markAsRead(ids: List<Int>): Int

    @Query("DELETE FROM notifications_table WHERE id = :id")
    fun deleteById(id: Int): Int

    @Query("DELETE FROM notifications_table WHERE timeStampMs < :cutoffMs")
    fun deleteBefore(cutoffMs: Long)
}

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_profile_table WHERE sessionType = :sessionType")
    fun fetchProfile(sessionType: SessionType): FocusProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertProfile(profile: FocusProfileEntity)

    @Query("SELECT * FROM focus_sessions_table WHERE id = :id")
    fun fetchSessionById(id: Int): FocusSessionEntity?

    @Query("SELECT * FROM focus_sessions_table WHERE state = 0 LIMIT 1")
    fun fetchLastActiveSession(): FocusSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertSession(session: FocusSessionEntity): Long

    @Update
    fun updateSession(session: FocusSessionEntity)

    @Query("SELECT COUNT(id) FROM focus_sessions_table WHERE state = :state")
    fun countByState(state: SessionState): Int

    @Query("SELECT COALESCE(SUM(durationSecs), 0) FROM focus_sessions_table WHERE state != 0")
    fun sumCompletedDurationSec(): Int

    @Query("SELECT COALESCE(SUM(durationSecs), 0) FROM focus_sessions_table WHERE state != 0 AND startDateTimeMs BETWEEN :startMs AND :endMs")
    fun sumCompletedDurationInRangeSec(startMs: Long, endMs: Long): Int

    @Query("SELECT * FROM focus_sessions_table WHERE startDateTimeMs BETWEEN :startMs AND :endMs ORDER BY startDateTimeMs DESC")
    fun fetchSessionsInRange(startMs: Long, endMs: Long): List<FocusSessionEntity>
}

@Dao
interface CrashLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(logs: List<CrashLogEntity>)

    @Query("SELECT * FROM crash_logs_table ORDER BY timeStampMs DESC")
    fun fetchAll(): List<CrashLogEntity>

    @Query("DELETE FROM crash_logs_table WHERE timeStampMs < :cutoffMs")
    fun deleteBefore(cutoffMs: Long)

    @Query("DELETE FROM crash_logs_table")
    fun clearAll(): Int
}

@Dao
interface UniqueConfigDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveMindfulSettings(settings: MindfulSettingsEntity)

    @Query("SELECT * FROM mindful_settings_table WHERE id = 0")
    fun loadMindfulSettings(): MindfulSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveParentalControls(controls: ParentalControlsEntity)

    @Query("SELECT * FROM parental_controls_table WHERE id = 0")
    fun loadParentalControls(): ParentalControlsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveBedtimeSchedule(schedule: BedtimeScheduleEntity)

    @Query("SELECT * FROM bedtime_schedule_table WHERE id = 0")
    fun loadBedtimeSchedule(): BedtimeScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveFocusMode(mode: FocusModeEntity)

    @Query("SELECT * FROM focus_mode_table WHERE id = 0")
    fun loadFocusMode(): FocusModeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveWellbeing(wellbeing: WellbeingEntity)

    @Query("SELECT * FROM wellbeing_table WHERE id = 0")
    fun loadWellbeing(): WellbeingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveSharedUniqueData(data: SharedUniqueDataEntity)

    @Query("SELECT * FROM shared_unique_data_table WHERE id = 0")
    fun loadSharedUniqueData(): SharedUniqueDataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveNotificationSettings(settings: NotificationSettingsEntity)

    @Query("SELECT * FROM notification_settings_table WHERE id = 0")
    fun loadNotificationSettings(): NotificationSettingsEntity?
}
