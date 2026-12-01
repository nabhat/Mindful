package com.mindful.android.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class DateTimeUtilsTest {

    @Test
    fun secondsToTimeStr_formatsZeroAndSubMinuteCorrectly() {
        assertEquals("00m 00s", DateTimeUtils.secondsToTimeStr(0))
        assertEquals("00m 45s", DateTimeUtils.secondsToTimeStr(45))
    }

    @Test
    fun secondsToTimeStr_formatsMinutesAndHoursCorrectly() {
        assertEquals("05m 09s", DateTimeUtils.secondsToTimeStr(5 * 60 + 9))
        assertEquals("02h 43m 09s", DateTimeUtils.secondsToTimeStr(2 * 3600 + 43 * 60 + 9))
    }

    @Test
    fun minutesToTimeStr_formatsMinutesAndHoursCorrectly() {
        assertEquals("0m", DateTimeUtils.minutesToTimeStr(0))
        assertEquals("45m", DateTimeUtils.minutesToTimeStr(45))
        assertEquals("60m", DateTimeUtils.minutesToTimeStr(60))
        assertEquals("2h", DateTimeUtils.minutesToTimeStr(120))
        assertEquals("2h 15m", DateTimeUtils.minutesToTimeStr(135))
        assertEquals("1h 5m", DateTimeUtils.minutesToTimeStr(-65))
    }

    @Test
    fun todToTodayCal_setsHourMinuteAndZeroesSeconds() {
        val cal = DateTimeUtils.todToTodayCal(14 * 60 + 35)
        assertEquals(14, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(35, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
        assertEquals(0, cal.get(Calendar.MILLISECOND))
    }
}
