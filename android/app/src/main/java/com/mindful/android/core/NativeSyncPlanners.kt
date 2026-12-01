package com.mindful.android.core

import com.mindful.android.models.AppRestriction
import java.util.Calendar
import java.util.TimeZone

/**
 * Pure Kotlin representation of a stored app restriction row for startup sync.
 */
data class RestrictionSyncRecord(
    val restriction: AppRestriction,
    val periodDurationInMins: Int = 0,
    val canAccessInternet: Boolean = true,
)

data class PartitionedRestrictions(
    val activeRestrictions: List<AppRestriction>,
    val internetBlockedPackages: List<String>,
)

/**
 * Partitions persisted app restrictions into active tracker restrictions and VPN-blocked packages.
 */
object RestrictionSyncPlanner {
    fun partitionRestrictions(
        records: List<RestrictionSyncRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): PartitionedRestrictions {
        val internetBlocked = ArrayList<String>()
        val active = ArrayList<AppRestriction>()

        for (record in records) {
            val r = record.restriction
            if (!record.canAccessInternet && r.appPackage.isNotEmpty()) {
                internetBlocked.add(r.appPackage)
            }

            val isActive = r.timerSec > 0 ||
                record.periodDurationInMins > 0 ||
                r.launchLimit > 0 ||
                r.associatedGroupId != null ||
                r.hardBlockUntilMs > nowMs

            if (isActive) {
                active.add(r)
            }
        }

        return PartitionedRestrictions(
            activeRestrictions = active,
            internetBlockedPackages = internetBlocked,
        )
    }
}

data class MidnightRetentionWindow(
    val todayStartMs: Long,
    val yesterdayStartMs: Long,
    val usageDeleteBeforeMs: Long,
    val notificationDeleteBeforeSec: Long,
)

/**
 * Computes midnight usage backup bounds and history cleanup cutoffs.
 */
object MidnightRetentionPlanner {
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun computeWindow(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        usageHistoryWeeks: Int,
        notificationHistoryWeeks: Int,
    ): MidnightRetentionWindow {
        val todayCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val todayStartMs = todayCal.timeInMillis
        val yesterdayStartMs = todayStartMs - DAY_MS
        val usageRetentionMs = usageHistoryWeeks.coerceAtLeast(0) * 7L * DAY_MS
        val notificationRetentionMs = notificationHistoryWeeks.coerceAtLeast(0) * 7L * DAY_MS

        return MidnightRetentionWindow(
            todayStartMs = todayStartMs,
            yesterdayStartMs = yesterdayStartMs,
            usageDeleteBeforeMs = yesterdayStartMs - usageRetentionMs,
            notificationDeleteBeforeSec = (yesterdayStartMs - notificationRetentionMs) / 1000L,
        )
    }
}
