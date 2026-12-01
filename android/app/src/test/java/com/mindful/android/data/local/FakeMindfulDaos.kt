package com.mindful.android.data.local

import com.mindful.android.data.local.dao.AppRestrictionDao
import com.mindful.android.data.local.dao.AppUsageDao
import com.mindful.android.data.local.dao.CrashLogDao
import com.mindful.android.data.local.dao.FocusDao
import com.mindful.android.data.local.dao.NotificationDao
import com.mindful.android.data.local.dao.RestrictionGroupDao
import com.mindful.android.data.local.dao.UniqueConfigDao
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

class FakeAppRestrictionDao : AppRestrictionDao {
    private val store = LinkedHashMap<String, AppRestrictionEntity>()

    override fun fetchAll(): List<AppRestrictionEntity> = store.values.toList()

    override fun upsert(restriction: AppRestrictionEntity) {
        store[restriction.appPackage] = restriction
    }

    override fun upsertAll(restrictions: List<AppRestrictionEntity>) {
        restrictions.forEach { store[it.appPackage] = it }
    }

    override fun clearAll() {
        store.clear()
    }
}

class FakeAppUsageDao : AppUsageDao {
    private val store = LinkedHashMap<Pair<String, Long>, AppUsageEntity>()

    override fun fetchByDate(dateMs: Long): List<AppUsageEntity> =
        store.values.filter { it.dateMs == dateMs }

    override fun fetchInRange(startMs: Long, endMs: Long): List<AppUsageEntity> =
        store.values.filter { it.dateMs in startMs..endMs }

    override fun fetchForPackageInRange(
        packageName: String,
        startMs: Long,
        endMs: Long,
    ): List<AppUsageEntity> =
        store.values.filter { it.packageName == packageName && it.dateMs in startMs..endMs }

    override fun upsertAll(usages: List<AppUsageEntity>) {
        usages.forEach { store[it.packageName to it.dateMs] = it }
    }

    override fun deleteBefore(cutoffMs: Long) {
        store.entries.removeIf { it.value.dateMs < cutoffMs }
    }
}

class FakeRestrictionGroupDao : RestrictionGroupDao {
    private val store = LinkedHashMap<Int, RestrictionGroupEntity>()
    private var nextId = 1

    override fun fetchAll(): List<RestrictionGroupEntity> = store.values.toList()

    override fun fetchById(id: Int): RestrictionGroupEntity? = store[id]

    override fun insert(group: RestrictionGroupEntity): Long {
        val id = if (group.id > 0) group.id else nextId++
        if (id >= nextId) nextId = id + 1
        store[id] = group.copy(id = id)
        return id.toLong()
    }

    override fun update(group: RestrictionGroupEntity) {
        store[group.id] = group
    }

    override fun deleteById(id: Int): Int = if (store.remove(id) != null) 1 else 0

    override fun clearAll() {
        store.clear()
    }
}

class FakeNotificationDao : NotificationDao {
    private val store = LinkedHashMap<Int, NotificationEntity>()
    private var nextId = 1

    override fun insertAll(notifications: List<NotificationEntity>) {
        notifications.forEach { item ->
            val id = if (item.id > 0) item.id else nextId++
            if (id >= nextId) nextId = id + 1
            store[id] = item.copy(id = id)
        }
    }

    override fun fetchUnreadSince(sinceMs: Long): List<NotificationEntity> =
        store.values
            .filter { !it.isRead && it.timeStampMs >= sinceMs }
            .sortedByDescending { it.timeStampMs }

    override fun fetchInRange(startMs: Long, endMs: Long): List<NotificationEntity> =
        store.values
            .filter { it.timeStampMs in startMs..endMs }
            .sortedWith(compareByDescending<NotificationEntity> { it.timeStampMs }.thenByDescending { it.isRead })

    override fun search(query: String): List<NotificationEntity> {
        val q = query.lowercase()
        return store.values.filter {
            it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
        }
    }

    override fun markAsRead(ids: List<Int>): Int {
        var updated = 0
        ids.forEach { id ->
            store[id]?.let {
                store[id] = it.copy(isRead = true)
                updated++
            }
        }
        return updated
    }

    override fun deleteById(id: Int): Int = if (store.remove(id) != null) 1 else 0

    override fun deleteBefore(cutoffMs: Long) {
        store.entries.removeIf { it.value.timeStampMs < cutoffMs }
    }
}

class FakeFocusDao : FocusDao {
    private val profiles = LinkedHashMap<SessionType, FocusProfileEntity>()
    private val sessions = LinkedHashMap<Int, FocusSessionEntity>()
    private var nextSessionId = 1

    override fun fetchProfile(sessionType: SessionType): FocusProfileEntity? = profiles[sessionType]

    override fun upsertProfile(profile: FocusProfileEntity) {
        profiles[profile.sessionType] = profile
    }

    override fun fetchSessionById(id: Int): FocusSessionEntity? = sessions[id]

    override fun fetchLastActiveSession(): FocusSessionEntity? =
        sessions.values.firstOrNull { it.state == SessionState.ACTIVE }

    override fun insertSession(session: FocusSessionEntity): Long {
        val id = if (session.id > 0) session.id else nextSessionId++
        if (id >= nextSessionId) nextSessionId = id + 1
        sessions[id] = session.copy(id = id)
        return id.toLong()
    }

    override fun updateSession(session: FocusSessionEntity) {
        sessions[session.id] = session
    }

    override fun countByState(state: SessionState): Int =
        sessions.values.count { it.state == state }

    override fun sumCompletedDurationSec(): Int =
        sessions.values.filter { it.state != SessionState.ACTIVE }.sumOf { it.durationSecs }

    override fun sumCompletedDurationInRangeSec(startMs: Long, endMs: Long): Int =
        sessions.values
            .filter { it.state != SessionState.ACTIVE && it.startDateTimeMs in startMs..endMs }
            .sumOf { it.durationSecs }

    override fun fetchSessionsInRange(startMs: Long, endMs: Long): List<FocusSessionEntity> =
        sessions.values
            .filter { it.startDateTimeMs in startMs..endMs }
            .sortedByDescending { it.startDateTimeMs }
}

class FakeCrashLogDao : CrashLogDao {
    private val store = ArrayList<CrashLogEntity>()
    private var nextId = 1

    override fun insertAll(logs: List<CrashLogEntity>) {
        logs.forEach { log ->
            val id = if (log.id > 0) log.id else nextId++
            store.add(log.copy(id = id))
        }
    }

    override fun fetchAll(): List<CrashLogEntity> = store.sortedByDescending { it.timeStampMs }

    override fun deleteBefore(cutoffMs: Long) {
        store.removeIf { it.timeStampMs < cutoffMs }
    }

    override fun clearAll(): Int {
        val count = store.size
        store.clear()
        return count
    }
}

class FakeUniqueConfigDao : UniqueConfigDao {
    private var mindfulSettings: MindfulSettingsEntity? = null
    private var parentalControls: ParentalControlsEntity? = null
    private var bedtimeSchedule: BedtimeScheduleEntity? = null
    private var focusMode: FocusModeEntity? = null
    private var wellbeing: WellbeingEntity? = null
    private var sharedUniqueData: SharedUniqueDataEntity? = null
    private var notificationSettings: NotificationSettingsEntity? = null

    override fun saveMindfulSettings(settings: MindfulSettingsEntity) {
        mindfulSettings = settings
    }

    override fun loadMindfulSettings(): MindfulSettingsEntity? = mindfulSettings

    override fun saveParentalControls(controls: ParentalControlsEntity) {
        parentalControls = controls
    }

    override fun loadParentalControls(): ParentalControlsEntity? = parentalControls

    override fun saveBedtimeSchedule(schedule: BedtimeScheduleEntity) {
        bedtimeSchedule = schedule
    }

    override fun loadBedtimeSchedule(): BedtimeScheduleEntity? = bedtimeSchedule

    override fun saveFocusMode(mode: FocusModeEntity) {
        focusMode = mode
    }

    override fun loadFocusMode(): FocusModeEntity? = focusMode

    override fun saveWellbeing(wellbeing: WellbeingEntity) {
        this.wellbeing = wellbeing
    }

    override fun loadWellbeing(): WellbeingEntity? = wellbeing

    override fun saveSharedUniqueData(data: SharedUniqueDataEntity) {
        sharedUniqueData = data
    }

    override fun loadSharedUniqueData(): SharedUniqueDataEntity? = sharedUniqueData

    override fun saveNotificationSettings(settings: NotificationSettingsEntity) {
        notificationSettings = settings
    }

    override fun loadNotificationSettings(): NotificationSettingsEntity? = notificationSettings
}
