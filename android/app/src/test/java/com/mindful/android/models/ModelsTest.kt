package com.mindful.android.models

import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.enums.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    @Test
    fun reminderTypeFromName_mapsKnownValuesAndDefaultsToNone() {
        assertEquals(ReminderType.NONE, ReminderType.fromName("none"))
        assertEquals(ReminderType.TOAST, ReminderType.fromName("toast"))
        assertEquals(ReminderType.NOTIFICATION, ReminderType.fromName("notification"))
        assertEquals(ReminderType.MODAL_SHEET, ReminderType.fromName("modalSheet"))
        assertEquals(ReminderType.NONE, ReminderType.fromName("unknown"))
    }

    @Test
    fun platformFeaturesFromName_mapsKnownValuesAndReturnsNullForUnknown() {
        assertEquals(PlatformFeatures.YOUTUBE_SHORTS, PlatformFeatures.fromName("youtubeShorts"))
        assertEquals(PlatformFeatures.INSTAGRAM_REELS, PlatformFeatures.fromName("instagramReels"))
        assertNull(PlatformFeatures.fromName("unknownFeature"))
    }

    @Test
    fun appRestrictionFromJson_parsesFieldsAndNullableGroupId() {
        val json = """
            {
              "appPackage": "com.instagram.android",
              "timerSec": 900,
              "launchLimit": 5,
              "activePeriodStart": 480,
              "activePeriodEnd": 1320,
              "reminderType": "notification",
              "associatedGroupId": null
            }
        """.trimIndent()

        val model = AppRestriction.fromJson(json)
        assertEquals("com.instagram.android", model.appPackage)
        assertEquals(900, model.timerSec)
        assertEquals(5, model.launchLimit)
        assertEquals(480, model.activePeriodStart)
        assertEquals(1320, model.activePeriodEnd)
        assertEquals(ReminderType.NOTIFICATION, model.reminderType)
        assertNull(model.associatedGroupId)
    }

    @Test
    fun bedtimeScheduleFromJson_parsesScheduleDaysAndApps() {
        val json = """
            {
              "isScheduleOn": true,
              "shouldStartDnd": true,
              "scheduleStartTime": 1350,
              "scheduleDurationInMins": 480,
              "distractingApps": ["com.reddit.frontpage"],
              "scheduleDays": [false, true, true, true, true, true, false]
            }
        """.trimIndent()

        val model = BedtimeSchedule.fromJson(json)
        assertTrue(model.isScheduleOn)
        assertTrue(model.shouldStartDnd)
        assertEquals(1350, model.scheduleStartTime)
        assertEquals(480, model.scheduleDurationInMins)
        assertEquals(setOf("com.reddit.frontpage"), model.distractingApps)
        assertEquals(listOf(false, true, true, true, true, true, false), model.scheduleDays)
    }

    @Test
    fun focusSessionFromJson_parsesDurationSecondsKeyCorrectly() {
        val json = """
            {
              "toggleDnd": true,
              "startTimeMsEpoch": 1700000000000,
              "durationSeconds": 1500,
              "distractingApps": ["com.google.android.youtube"]
            }
        """.trimIndent()

        val model = FocusSession.fromJson(json)
        assertTrue(model.toggleDnd)
        assertEquals(1700000000000L, model.startTimeMsEpoch)
        assertEquals(1500, model.durationSecs)
        assertEquals(setOf("com.google.android.youtube"), model.distractingApps)
    }

    @Test
    fun wellbeingFromJson_convertsAllowedShortsSecToMsAndFiltersUnknownFeatures() {
        val json = """
            {
              "allowedShortsTimeSec": 600,
              "blockedFeatures": ["youtubeShorts", "instagramReels", "unknown"],
              "blockNsfwSites": true,
              "blockedWebsites": ["example.com"],
              "nsfwWebsites": ["bad.example"]
            }
        """.trimIndent()

        val model = Wellbeing.fromJson(json)
        assertEquals(600_000L, model.allowedShortsTimeMs)
        assertEquals(setOf(PlatformFeatures.YOUTUBE_SHORTS, PlatformFeatures.INSTAGRAM_REELS), model.blockedFeatures)
        assertTrue(model.blockNsfwSites)
        assertEquals(setOf("example.com"), model.blockedWebsites)
        assertEquals(setOf("bad.example"), model.nsfwWebsites)
    }

    @Test
    fun notificationSettingsFromJson_filtersInactiveSchedulesAndSortsByTime() {
        val s1 = """{"label":"Evening","time":1140,"isActive":true}"""
        val s2 = """{"label":"Disabled","time":600,"isActive":false}"""
        val s3 = """{"label":"Morning","time":540,"isActive":true}"""
        val schedulesArr = org.json.JSONArray(listOf(s1, s2, s3)).toString()
        val json = org.json.JSONObject().apply {
            put("storeNonBatchedToo", true)
            put("recapType", 1)
            put("batchedApps", org.json.JSONArray(listOf("com.whatsapp")))
            put("schedules", schedulesArr)
        }.toString()

        val model = NotificationSettings.fromJson(json)
        assertTrue(model.storeNonBatchedToo)
        assertFalse(model.recapSummeryOnly)
        assertEquals(setOf("com.whatsapp"), model.batchedApps)
        assertEquals(2, model.schedules.size)
        assertEquals("Morning", model.schedules[0].label)
        assertEquals("Evening", model.schedules[1].label)
    }
}
