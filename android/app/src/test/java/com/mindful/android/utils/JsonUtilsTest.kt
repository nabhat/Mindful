package com.mindful.android.utils

import com.mindful.android.enums.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonUtilsTest {

    @Test
    fun parseIntList_handlesValidAndInvalidInputs() {
        assertEquals(listOf(1, 2, 3), JsonUtils.parseIntList("[1, 2, 3]"))
        assertEquals(listOf(9), JsonUtils.parseIntList(null, listOf(9)))
        assertEquals(listOf(7), JsonUtils.parseIntList("invalid", listOf(7)))
    }

    @Test
    fun parseBooleanList_handlesValidAndInvalidInputs() {
        assertEquals(listOf(true, false, true), JsonUtils.parseBooleanList("[true, false, true]"))
        assertEquals(listOf(false), JsonUtils.parseBooleanList(null, listOf(false)))
        assertEquals(listOf(true), JsonUtils.parseBooleanList("{bad}", listOf(true)))
    }

    @Test
    fun parseBooleanListFromInt_mapsOnesToTrueAndZerosToFalse() {
        assertEquals(listOf(true, false, true), JsonUtils.parseBooleanListFromInt("[1, 0, 1]"))
        assertEquals(listOf(false), JsonUtils.parseBooleanListFromInt("not-json", listOf(false)))
    }

    @Test
    fun parseStringSet_parsesUniqueStringsAndHandlesFailures() {
        assertEquals(setOf("a", "b"), JsonUtils.parseStringSet("[\"a\", \"b\", \"a\"]"))
        assertEquals(setOf("fallback"), JsonUtils.parseStringSet(null, setOf("fallback")))
    }

    @Test
    fun parseAppRestrictionsMap_deserializesListOfEncodedRestrictions() {
        val item1 = "{\"appPackage\":\"com.example.one\",\"timerSec\":600,\"reminderType\":\"modalSheet\"}"
        val item2 = "{\"appPackage\":\"com.example.two\",\"timerSec\":1200,\"associatedGroupId\":4}"
        val payload = org.json.JSONArray(listOf(item1, item2)).toString()

        val result = JsonUtils.parseAppRestrictionsMap(payload)
        assertEquals(2, result.size)
        assertEquals(600, result["com.example.one"]?.timerSec)
        assertEquals(ReminderType.MODAL_SHEET, result["com.example.one"]?.reminderType)
        assertEquals(4, result["com.example.two"]?.associatedGroupId)
        assertTrue(JsonUtils.parseAppRestrictionsMap("").isEmpty())
    }

    @Test
    fun parseRestrictionGroupsMap_deserializesListOfEncodedGroups() {
        val groupJson = "{\"id\":3,\"groupName\":\"Social\",\"timerSec\":1800,\"distractingApps\":[\"com.ig\",\"com.x\"]}"
        val payload = org.json.JSONArray(listOf(groupJson)).toString()

        val result = JsonUtils.parseRestrictionGroupsMap(payload)
        assertEquals(1, result.size)
        assertEquals("Social", result[3]?.groupName)
        assertEquals(setOf("com.ig", "com.x"), result[3]?.distractingApps)
    }
}
