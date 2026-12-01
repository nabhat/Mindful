package com.mindful.android.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UtilsTest {

    @Test
    fun formatDataMBs_formatsMegabytesAndGigabytes() {
        assertEquals("0mb", Utils.formatDataMBs(0))
        assertEquals("512mb", Utils.formatDataMBs(512))
        assertEquals("1.00gb", Utils.formatDataMBs(1024))
        assertEquals("1.50gb", Utils.formatDataMBs(1536))
        assertEquals("250mb", Utils.formatDataMBs(-250))
    }

    @Test
    fun validateHttpsProtocol_normalizesScheme() {
        assertEquals("https://example.com", Utils.validateHttpsProtocol("https://example.com"))
        assertEquals("https://example.com", Utils.validateHttpsProtocol("http://example.com"))
        assertEquals("https://example.com", Utils.validateHttpsProtocol("example.com"))
    }

    @Test
    fun parseHostNameFromUrl_extractsAndStripsMobilePrefixes() {
        assertEquals("youtube.com", Utils.parseHostNameFromUrl("https://m.youtube.com/watch?v=123"))
        assertEquals("facebook.com", Utils.parseHostNameFromUrl("https://mobile.facebook.com/feed"))
        assertEquals("example.com", Utils.parseHostNameFromUrl("https://www.example.com/path/page"))
        assertEquals("example.com", Utils.parseHostNameFromUrl("https://example.com/path/page"))
        assertEquals("reddit.com", Utils.parseHostNameFromUrl("www.reddit.com/r/android"))
        assertEquals("instagram.com", Utils.parseHostNameFromUrl("m.instagram.com/reels"))
        assertNull(Utils.parseHostNameFromUrl(""))
    }
}
