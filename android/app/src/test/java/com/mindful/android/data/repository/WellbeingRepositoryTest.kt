package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.models.Wellbeing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WellbeingRepositoryTest {

    private val pushedWellbeing = mutableListOf<Wellbeing>()
    private lateinit var repository: WellbeingRepository

    @Before
    fun setUp() {
        pushedWellbeing.clear()
        repository = WellbeingRepository(
            uniqueConfigDao = FakeUniqueConfigDao(),
            serviceTarget = object : WellbeingServiceTarget {
                override fun updateWellBeingSettingsJson(json: String) {
                    pushedWellbeing.add(Wellbeing.fromJson(json))
                }
            },
        )
    }

    @Test
    fun toggleFeatureAndShortsTime_persistsAndSyncsNegativeOneForImmediateBlock() {
        val afterFeature = repository.toggleBlockedFeature(PlatformFeatures.YOUTUBE_SHORTS)
        assertEquals(listOf(PlatformFeatures.YOUTUBE_SHORTS), afterFeature.blockedFeatures)
        assertEquals(setOf(PlatformFeatures.YOUTUBE_SHORTS), pushedWellbeing.last().blockedFeatures)

        val immediateBlock = repository.setAllowedShortsTimeSec(0)
        assertEquals(-1, immediateBlock.allowedShortsTimeSec)
        assertEquals(-1000L, pushedWellbeing.last().allowedShortsTimeMs)

        val timed = repository.setAllowedShortsTimeSec(900)
        assertEquals(900, timed.allowedShortsTimeSec)
        assertEquals(900_000L, pushedWellbeing.last().allowedShortsTimeMs)
    }

    @Test
    fun websitesAndNsfw_normalizesHostsDeduplicatesAndKeepsNsfwImmutable() {
        val afterToggleNsfw = repository.toggleBlockNsfwSites()
        assertTrue(afterToggleNsfw.blockNsfwSites)
        assertTrue(pushedWellbeing.last().blockNsfwSites)

        val addedHost = repository.addBlockedWebsite("https://m.youtube.com/shorts/abc")
        assertEquals("youtube.com", addedHost)
        assertNull(repository.addBlockedWebsite("youtube.com"))
        assertNull(repository.addBlockedWebsite("   "))

        assertEquals(listOf("youtube.com"), repository.loadWellbeing().blockedWebsites)

        val afterRemove = repository.removeBlockedWebsite("youtube.com")
        assertTrue(afterRemove.blockedWebsites.isEmpty())

        val nsfwHost = repository.addNsfwWebsite("https://www.bad.example/path")
        assertEquals("bad.example", nsfwHost)
        assertEquals(listOf("bad.example"), repository.loadWellbeing().nsfwWebsites)
        assertEquals(setOf("bad.example"), pushedWellbeing.last().nsfwWebsites)

        val stillNsfw = repository.removeBlockedWebsite("bad.example")
        assertEquals(listOf("bad.example"), stillNsfw.nsfwWebsites)
        assertFalse(pushedWellbeing.isEmpty())
    }
}
