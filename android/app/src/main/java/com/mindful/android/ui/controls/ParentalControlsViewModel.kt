package com.mindful.android.ui.controls

import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.repository.ParentalControlsRepository
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

data class ParentalControlsUiState(
    val isLoading: Boolean = true,
    val controls: ParentalControlsEntity = ParentalControlsEntity(),
    val isAdminGranted: Boolean = false,
    val hasActiveHardBlock: Boolean = false,
) {
    val canDisableAdmin: Boolean
        get() = HardBlockPolicy.canDisableDeviceAdmin(controls, hasActiveHardBlock)
}

class ParentalControlsViewModel(
    private val repository: ParentalControlsRepository,
    private val isAdminGrantedProvider: () -> Boolean,
    private val requestAdminPermissionAction: () -> Unit,
    private val disableAdminAction: () -> Unit,
    private val hasActiveHardBlockProvider: () -> Boolean = { false },
    private val runImmediately: Boolean = false,
) {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val _uiState = MutableStateFlow(ParentalControlsUiState())
    val uiState: StateFlow<ParentalControlsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        execute {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    controls = repository.loadControls(),
                    isAdminGranted = isAdminGrantedProvider(),
                    hasActiveHardBlock = hasActiveHardBlockProvider(),
                )
            }
        }
    }

    fun requestAdmin() {
        requestAdminPermissionAction()
        refresh()
    }

    fun disableAdmin() {
        execute {
            val controls = repository.loadControls()
            val hasHardBlock = hasActiveHardBlockProvider()
            if (HardBlockPolicy.canDisableDeviceAdmin(controls, hasHardBlock)) {
                disableAdminAction()
            }
            _uiState.update {
                it.copy(
                    controls = controls,
                    isAdminGranted = isAdminGrantedProvider(),
                    hasActiveHardBlock = hasHardBlock,
                )
            }
        }
    }

    fun toggleProtectedAccess() = mutate { repository.toggleProtectedAccess() }
    fun toggleBlockUninstallInSettings() = mutate { repository.toggleBlockUninstallInSettings() }
    fun toggleInvincibleMode() = mutate { repository.toggleInvincibleMode() }
    fun setUninstallWindowTime(minutes: Int) = mutate { repository.setUninstallWindowTime(minutes) }
    fun setInvincibleWindowTime(minutes: Int) = mutate { repository.setInvincibleWindowTime(minutes) }
    fun toggleIncludeAppsTimer() = mutate { repository.toggleIncludeAppsTimer() }
    fun toggleIncludeAppsLaunchLimit() = mutate { repository.toggleIncludeAppsLaunchLimit() }
    fun toggleIncludeAppsActivePeriod() = mutate { repository.toggleIncludeAppsActivePeriod() }
    fun toggleIncludeGroupsTimer() = mutate { repository.toggleIncludeGroupsTimer() }
    fun toggleIncludeGroupsActivePeriod() = mutate { repository.toggleIncludeGroupsActivePeriod() }
    fun toggleIncludeShortsTimer() = mutate { repository.toggleIncludeShortsTimer() }
    fun toggleIncludeBedtimeSchedule() = mutate { repository.toggleIncludeBedtimeSchedule() }
    fun lockSettingForDays(setting: HardLockedSetting, days: Int) =
        mutate { repository.lockSettingForDays(setting, days) }

    fun dispose() {
        ioExecutor.shutdown()
    }

    private fun mutate(action: () -> ParentalControlsEntity) {
        execute {
            val updated = action()
            _uiState.update { it.copy(controls = updated) }
        }
    }

    private fun execute(block: () -> Unit) {
        if (runImmediately) block() else ioExecutor.execute(block)
    }
}
