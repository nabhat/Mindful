package com.mindful.android.data.local

import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.RecapType
import com.mindful.android.enums.ReminderType
import com.mindful.android.enums.SessionState
import com.mindful.android.enums.SessionType
import com.mindful.android.models.NotificationSchedule
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomConvertersTest {

    private val converters = MindfulTypeConverters()

    @Test
    fun stringList_roundTripsAndFallsBackOnMalformedJson() {
        val original = listOf("com.app.one", "com.app.two")
        val encoded = converters.fromStringList(original)
        assertEquals(original, converters.toStringList(encoded))
        assertEquals(emptyList<String>(), converters.toStringList("not-json"))
        assertEquals(emptyList<String>(), converters.toStringList(null))
    }

    @Test
    fun booleanList_roundTripsAndFallsBackOnMalformedJson() {
        val original = listOf(true, false, true, false, true, false, false)
        val encoded = converters.fromBooleanList(original)
        assertEquals(original, converters.toBooleanList(encoded))
        assertEquals(emptyList<Boolean>(), converters.toBooleanList("{bad}"))
    }

    @Test
    fun platformFeaturesList_roundTripsAndSkipsUnknownEntries() {
        val original = listOf(PlatformFeatures.YOUTUBE_SHORTS, PlatformFeatures.INSTAGRAM_REELS)
        val encoded = converters.fromPlatformFeaturesList(original)
        assertEquals(original, converters.toPlatformFeaturesList(encoded))
        assertEquals(
            listOf(PlatformFeatures.YOUTUBE_SHORTS),
            converters.toPlatformFeaturesList("[\"YOUTUBE_SHORTS\", \"UNKNOWN_ENTRY\"]")
        )
    }

    @Test
    fun notificationSchedules_roundTripsCorrectly() {
        val original = listOf(
            NotificationSchedule(label = "Morning", todMinutes = 480, isActive = true),
            NotificationSchedule(label = "Night", todMinutes = 1260, isActive = false),
        )
        val encoded = converters.fromNotificationScheduleList(original)
        assertEquals(original, converters.toNotificationScheduleList(encoded))
        assertEquals(emptyList<NotificationSchedule>(), converters.toNotificationScheduleList("bad"))
    }

    @Test
    fun enums_roundTripOrdinalsAndNamesSafely() {
        assertEquals(ReminderType.MODAL_SHEET, converters.toReminderType(converters.fromReminderType(ReminderType.MODAL_SHEET)))
        assertEquals(SessionType.PROGRAMMING, converters.toSessionType(converters.fromSessionType(SessionType.PROGRAMMING)))
        assertEquals(SessionState.SUCCESSFUL, converters.toSessionState(converters.fromSessionState(SessionState.SUCCESSFUL)))
        assertEquals(AppThemeMode.DARK, converters.toAppThemeMode(converters.fromAppThemeMode(AppThemeMode.DARK)))
        assertEquals(DefaultHomeTab.STATISTICS, converters.toDefaultHomeTab(converters.fromDefaultHomeTab(DefaultHomeTab.STATISTICS)))
        assertEquals(RecapType.ALL_NOTIFICATIONS, converters.toRecapType(converters.fromRecapType(RecapType.ALL_NOTIFICATIONS)))
    }
}
