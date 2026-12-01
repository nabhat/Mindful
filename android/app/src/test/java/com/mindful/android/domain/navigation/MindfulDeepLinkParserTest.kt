package com.mindful.android.domain.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MindfulDeepLinkParserTest {

    @Test
    fun parse_mapsAllSupportedMindfulOpenUris() {
        assertEquals(DeepLinkDestination.Home, MindfulDeepLinkParser.parse("com.mindful.android://open/home?tab=0"))
        assertEquals(DeepLinkDestination.Apps, MindfulDeepLinkParser.parse("com.mindful.android://open/home?tab=1"))
        assertEquals(DeepLinkDestination.Notifications, MindfulDeepLinkParser.parse("com.mindful.android://open/home?tab=2"))
        assertEquals(DeepLinkDestination.Bedtime, MindfulDeepLinkParser.parse("com.mindful.android://open/home?tab=3"))
        assertEquals(DeepLinkDestination.Focus, MindfulDeepLinkParser.parse("com.mindful.android://open/focus"))
        assertEquals(DeepLinkDestination.Focus, MindfulDeepLinkParser.parse("com.mindful.android://open/activeSession"))
        assertEquals(DeepLinkDestination.ParentalControls, MindfulDeepLinkParser.parse("com.mindful.android://open/parentalControls"))
        assertEquals(DeepLinkDestination.RestrictionGroups, MindfulDeepLinkParser.parse("com.mindful.android://open/restrictionGroups"))
        assertEquals(DeepLinkDestination.Blocking, MindfulDeepLinkParser.parse("com.mindful.android://open/shortsBlocking"))
        assertEquals(DeepLinkDestination.Blocking, MindfulDeepLinkParser.parse("com.mindful.android://open/websitesBlocking"))
        assertEquals(DeepLinkDestination.Notifications, MindfulDeepLinkParser.parse("com.mindful.android://open/notifications"))
        assertEquals(DeepLinkDestination.Settings, MindfulDeepLinkParser.parse("com.mindful.android://open/settings?tab=1"))
        assertEquals(
            DeepLinkDestination.AppDetails("com.instagram.android"),
            MindfulDeepLinkParser.parse("com.mindful.android://open/appDashboard?package=com.instagram.android&usageType=1")
        )
    }

    @Test
    fun parse_rejectsInvalidSchemeHostOrUnknownPath() {
        assertNull(MindfulDeepLinkParser.parse(null))
        assertNull(MindfulDeepLinkParser.parse(""))
        assertNull(MindfulDeepLinkParser.parse("https://example.com/home"))
        assertNull(MindfulDeepLinkParser.parse("com.mindful.android://unknown/home"))
        assertNull(MindfulDeepLinkParser.parse("com.mindful.android://open/doesNotExist"))
    }
}
