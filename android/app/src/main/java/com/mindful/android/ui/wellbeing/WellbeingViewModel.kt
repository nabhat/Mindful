package com.mindful.android.ui.wellbeing

import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.data.repository.WellbeingRepository
import com.mindful.android.enums.PlatformFeatures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

data class WellbeingUiState(
    val isLoading: Boolean = true,
    val wellbeing: WellbeingEntity = WellbeingEntity(),
    val shortsScreenTimeMs: Long = 0L,
    val lastWebsiteMessage: String? = null,
)

class WellbeingViewModel(
    private val repository: WellbeingRepository,
    private val shortsScreenTimeProvider: () -> Long,
    private val runImmediately: Boolean = false,
) {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val _uiState = MutableStateFlow(WellbeingUiState())
    val uiState: StateFlow<WellbeingUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        execute {
            val loaded = repository.loadWellbeing()
            val shortsMs = shortsScreenTimeProvider()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    wellbeing = loaded,
                    shortsScreenTimeMs = shortsMs,
                )
            }
        }
    }

    fun toggleFeature(feature: PlatformFeatures) {
        execute {
            val updated = repository.toggleBlockedFeature(feature)
            _uiState.update { it.copy(wellbeing = updated) }
        }
    }

    fun setAllowedShortsTimeSec(timeSec: Int) {
        execute {
            val updated = repository.setAllowedShortsTimeSec(timeSec)
            _uiState.update { it.copy(wellbeing = updated) }
        }
    }

    fun toggleBlockNsfwSites(controls: ParentalControlsEntity = ParentalControlsEntity()) {
        execute {
            val updated = repository.toggleBlockNsfwSites(controls = controls)
            _uiState.update { it.copy(wellbeing = updated) }
        }
    }

    fun lockNsfwSitesForDays(days: Int) {
        execute {
            val updated = repository.lockNsfwSitesForDays(days)
            _uiState.update {
                it.copy(
                    wellbeing = updated,
                    lastWebsiteMessage = "Locked adult site blocker for $days day(s).",
                )
            }
        }
    }

    fun addWebsite(rawInput: String, isNsfw: Boolean, hardBlockDays: Int = 0) {
        execute {
            val addedHost = if (isNsfw) {
                repository.addNsfwWebsite(rawInput)
            } else {
                repository.addBlockedWebsite(rawInput, hardBlockDays = hardBlockDays)
            }
            val refreshed = repository.loadWellbeing()
            _uiState.update {
                it.copy(
                    wellbeing = refreshed,
                    lastWebsiteMessage = if (addedHost != null) {
                        if (hardBlockDays > 0 && !isNsfw) {
                            "Hard-blocked $addedHost for $hardBlockDays day(s)."
                        } else {
                            "Added $addedHost"
                        }
                    } else {
                        "Invalid or duplicate website"
                    },
                )
            }
        }
    }

    fun lockWebsiteForDays(host: String, days: Int) {
        execute {
            val updated = repository.lockWebsiteForDays(host, days)
            _uiState.update {
                it.copy(
                    wellbeing = updated,
                    lastWebsiteMessage = "Locked $host for $days day(s).",
                )
            }
        }
    }

    fun removeBlockedWebsite(
        host: String,
        controls: ParentalControlsEntity = ParentalControlsEntity(),
    ) {
        execute {
            val updated = repository.removeBlockedWebsite(host, controls = controls)
            _uiState.update { it.copy(wellbeing = updated) }
        }
    }

    fun clearWebsiteMessage() {
        _uiState.update { it.copy(lastWebsiteMessage = null) }
    }

    fun dispose() {
        ioExecutor.shutdown()
    }

    private fun execute(block: () -> Unit) {
        if (runImmediately) block() else ioExecutor.execute(block)
    }
}
