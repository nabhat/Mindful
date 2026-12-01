package com.mindful.android.ui.wellbeing

import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.data.repository.WellbeingRepository
import com.mindful.android.data.repository.WellbeingServiceTarget
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.models.Wellbeing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WellbeingViewModelTest {

    @Test
    fun wellbeingActions_updateUiStateAndPersistChanges() {
        var syncedCount = 0
        val repo = WellbeingRepository(
            uniqueConfigDao = FakeUniqueConfigDao(),
            serviceTarget = object : WellbeingServiceTarget {
                override fun updateWellBeingSettingsJson(json: String) {
                    Wellbeing.fromJson(json)
                    syncedCount++
                }
            },
        )

        val vm = WellbeingViewModel(
            repository = repo,
            shortsScreenTimeProvider = { 180_000L },
            runImmediately = true,
        )

        assertEquals(180_000L, vm.uiState.value.shortsScreenTimeMs)
        assertEquals(30 * 60, vm.uiState.value.wellbeing.allowedShortsTimeSec)

        vm.toggleFeature(PlatformFeatures.INSTAGRAM_REELS)
        vm.setAllowedShortsTimeSec(600)
        vm.toggleBlockNsfwSites()
        vm.addWebsite("https://reddit.com/r/all", isNsfw = false)
        vm.addWebsite("https://adult.example/test", isNsfw = true)

        val state = vm.uiState.value
        assertEquals(listOf(PlatformFeatures.INSTAGRAM_REELS), state.wellbeing.blockedFeatures)
        assertEquals(600, state.wellbeing.allowedShortsTimeSec)
        assertTrue(state.wellbeing.blockNsfwSites)
        assertEquals(listOf("reddit.com"), state.wellbeing.blockedWebsites)
        assertEquals(listOf("adult.example"), state.wellbeing.nsfwWebsites)
        assertEquals(5, syncedCount)

        vm.removeBlockedWebsite("reddit.com")
        assertTrue(vm.uiState.value.wellbeing.blockedWebsites.isEmpty())
    }
}
