package com.mindful.android.data.repository

import com.mindful.android.core.RestrictionSyncPlanner
import com.mindful.android.data.local.dao.AppRestrictionDao
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppRestriction

/**
 * Manages persisted per-app limits in Room and pushes active restrictions/VPN blocks to native services.
 */
class AppRestrictionsRepository(
    private val dao: AppRestrictionDao,
    private val syncTarget: NativeServiceSyncTarget,
    private val onHardBlockChanged: (() -> Unit)? = null,
) {
    fun getAllRestrictions(): Map<String, AppRestrictionEntity> =
        dao.fetchAll().associateBy { it.appPackage }

    fun updateAppTimer(appPackage: String, timerSec: Int): AppRestrictionEntity {
        val current = getOrDefault(appPackage)
        return persistAndSync(current.copy(timerSec = timerSec.coerceAtLeast(0)), syncVpn = false)
    }

    fun updateLaunchLimit(appPackage: String, launchLimit: Int): AppRestrictionEntity {
        val current = getOrDefault(appPackage)
        return persistAndSync(current.copy(launchLimit = launchLimit.coerceAtLeast(0)), syncVpn = false)
    }

    fun setReminderType(appPackage: String, reminderType: ReminderType): AppRestrictionEntity {
        val current = getOrDefault(appPackage)
        return persistAndSync(current.copy(reminderType = reminderType), syncVpn = false)
    }

    fun updateActivePeriod(
        appPackage: String,
        startMinutes: Int,
        endMinutes: Int,
    ): AppRestrictionEntity {
        val current = getOrDefault(appPackage)
        val duration = computePeriodDurationMinutes(startMinutes, endMinutes)
        return persistAndSync(
            current.copy(
                activePeriodStart = startMinutes,
                activePeriodEnd = endMinutes,
                periodDurationInMins = duration,
            ),
            syncVpn = false,
        )
    }

    fun switchInternetAccess(appPackage: String, canAccessInternet: Boolean): AppRestrictionEntity {
        val current = getOrDefault(appPackage)
        return persistAndSync(current.copy(canAccessInternet = canAccessInternet), syncVpn = true)
    }

    /**
     * Activates or extends an outright multi-day hard block on [appPackage]. Active locks cannot be
     * shortened or cleared before their expiry timestamp.
     */
    fun setAppHardBlockDays(
        appPackage: String,
        days: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): AppRestrictionEntity {
        val current = getOrDefault(appPackage)
        val requestedUntil = HardBlockPolicy.computeUntilMs(days, nowMs)
        val mergedUntil = HardBlockPolicy.mergeMonotonic(current.hardBlockUntilMs, requestedUntil, nowMs)
        val updated = current.copy(hardBlockUntilMs = mergedUntil)
        dao.upsert(updated)
        syncAllToServices(nowMs)
        onHardBlockChanged?.invoke()
        return updated
    }

    fun saveLimits(
        appPackage: String,
        timerSec: Int,
        launchLimit: Int,
        reminderType: ReminderType,
        canAccessInternet: Boolean,
        activePeriodStart: Int? = null,
        activePeriodEnd: Int? = null,
    ): AppRestrictionEntity {
        val current = getOrDefault(appPackage)
        val resolvedStart = activePeriodStart ?: current.activePeriodStart
        val resolvedEnd = activePeriodEnd ?: current.activePeriodEnd
        val resolvedDuration = if (activePeriodStart != null && activePeriodEnd != null) {
            computePeriodDurationMinutes(resolvedStart, resolvedEnd)
        } else {
            current.periodDurationInMins
        }
        val updated = current.copy(
            timerSec = timerSec.coerceAtLeast(0),
            launchLimit = launchLimit.coerceAtLeast(0),
            reminderType = reminderType,
            canAccessInternet = canAccessInternet,
            activePeriodStart = resolvedStart,
            activePeriodEnd = resolvedEnd,
            periodDurationInMins = resolvedDuration,
        )
        dao.upsert(updated)
        syncAllToServices()
        return updated
    }

    private fun getOrDefault(appPackage: String): AppRestrictionEntity =
        dao.fetchAll().firstOrNull { it.appPackage == appPackage }
            ?: AppRestrictionEntity(appPackage = appPackage)

    private fun persistAndSync(
        entity: AppRestrictionEntity,
        syncVpn: Boolean,
    ): AppRestrictionEntity {
        dao.upsert(entity)
        val partitioned = RestrictionSyncPlanner.partitionRestrictions(
            dao.fetchAll().map { it.toSyncRecord() }
        )
        if (syncVpn) {
            syncTarget.updateInternetBlockedApps(partitioned.internetBlockedPackages.toSet())
        } else {
            val map = HashMap<String, AppRestriction>()
            partitioned.activeRestrictions.forEach { map[it.appPackage] = it }
            syncTarget.updateAppRestrictions(map)
        }
        return entity
    }

    private fun syncAllToServices(nowMs: Long = System.currentTimeMillis()) {
        val partitioned = RestrictionSyncPlanner.partitionRestrictions(
            dao.fetchAll().map { it.toSyncRecord() },
            nowMs = nowMs,
        )
        val map = HashMap<String, AppRestriction>()
        partitioned.activeRestrictions.forEach { map[it.appPackage] = it }
        syncTarget.updateAppRestrictions(map)
        syncTarget.updateInternetBlockedApps(partitioned.internetBlockedPackages.toSet())
    }

    private fun computePeriodDurationMinutes(startMinutes: Int, endMinutes: Int): Int {
        val diff = endMinutes - startMinutes
        return if (diff >= 0) diff else (24 * 60 + diff)
    }
}
