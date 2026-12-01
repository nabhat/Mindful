package com.mindful.android.core

import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppRestriction
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class BootAndMidnightSyncTest {

    @Test
    fun partitionRestrictionsForServices_extractsInternetBlockedAndActiveRestrictions() {
        val input = listOf(
            // Inactive restriction, internet allowed -> should be ignored
            RestrictionSyncRecord(
                restriction = AppRestriction(appPackage = "com.noop", timerSec = 0, launchLimit = 0, associatedGroupId = null),
                periodDurationInMins = 0,
                canAccessInternet = true,
            ),
            // Internet blocked only, no timer/limit -> goes to internetBlockedApps only
            RestrictionSyncRecord(
                restriction = AppRestriction(appPackage = "com.offline.only", timerSec = 0),
                periodDurationInMins = 0,
                canAccessInternet = false,
            ),
            // Active timer + internet blocked -> goes to both
            RestrictionSyncRecord(
                restriction = AppRestriction(
                    appPackage = "com.timed.blocked",
                    timerSec = 600,
                    reminderType = ReminderType.TOAST,
                ),
                periodDurationInMins = 0,
                canAccessInternet = false,
            ),
            // Active via group only -> goes to activeRestrictions
            RestrictionSyncRecord(
                restriction = AppRestriction(appPackage = "com.grouped", associatedGroupId = 2),
                periodDurationInMins = 0,
                canAccessInternet = true,
            ),
            // Active via period duration only -> goes to activeRestrictions
            RestrictionSyncRecord(
                restriction = AppRestriction(appPackage = "com.scheduled", activePeriodStart = 540, activePeriodEnd = 600),
                periodDurationInMins = 60,
                canAccessInternet = true,
            ),
        )

        val partitioned = RestrictionSyncPlanner.partitionRestrictions(input)

        assertEquals(
            listOf("com.offline.only", "com.timed.blocked"),
            partitioned.internetBlockedPackages
        )
        assertEquals(
            listOf("com.timed.blocked", "com.grouped", "com.scheduled"),
            partitioned.activeRestrictions.map { it.appPackage }
        )
    }

    @Test
    fun calculateMidnightWindow_computesYesterdayIntervalAndRetentionCutoffs() {
        val tz = TimeZone.getTimeZone("UTC")
        val nowCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 2, 0, 5, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val window = MidnightRetentionPlanner.computeWindow(
            nowMs = nowCal.timeInMillis,
            timeZone = tz,
            usageHistoryWeeks = 4,
            notificationHistoryWeeks = 2,
        )

        val expectedTodayStart = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 2, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val expectedYesterdayStart = expectedTodayStart - 24L * 60L * 60L * 1000L

        assertEquals(expectedTodayStart, window.todayStartMs)
        assertEquals(expectedYesterdayStart, window.yesterdayStartMs)
        assertEquals(
            expectedYesterdayStart - 28L * 24L * 60L * 60L * 1000L,
            window.usageDeleteBeforeMs
        )
        assertEquals(
            expectedYesterdayStart - 14L * 24L * 60L * 60L * 1000L,
            window.notificationDeleteBeforeSec * 1000L
        )
    }
}
