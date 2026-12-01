package com.mindful.android.ui.settings

import com.mindful.android.data.local.entities.CrashLogEntity
import com.mindful.android.data.local.entities.MindfulSettingsEntity
import com.mindful.android.data.repository.SettingsRepository
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

data class SettingsUiState(
    val isLoading: Boolean = true,
    val settings: MindfulSettingsEntity = MindfulSettingsEntity(),
    val excludedApps: List<String> = emptyList(),
    val crashLogs: List<CrashLogEntity> = emptyList(),
    val remainingEmergencyPasses: Int = SettingsRepository.DAILY_EMERGENCY_PASSES,
    val appVersion: String = "",
    val emergencyMessage: String? = null,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val appVersionProvider: () -> String,
    private val runImmediately: Boolean = false,
) {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        execute {
            val settings = repository.loadSettings()
            val excluded = repository.loadExcludedApps()
            val logs = repository.loadCrashLogs()
            val passes = repository.getRemainingEmergencyPasses()
            val version = appVersionProvider()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    settings = settings,
                    excludedApps = excluded,
                    crashLogs = logs,
                    remainingEmergencyPasses = passes,
                    appVersion = version,
                )
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) = mutateSettings { repository.setThemeMode(mode) }
    fun toggleAmoledDark() = mutateSettings { repository.toggleAmoledDark() }
    fun toggleDynamicColors() = mutateSettings { repository.toggleDynamicColors() }
    fun setDefaultHomeTab(tab: DefaultHomeTab) = mutateSettings { repository.setDefaultHomeTab(tab) }
    fun setUsageHistoryWeeks(weeks: Int) = mutateSettings { repository.setUsageHistoryWeeks(weeks) }
    fun markOnboardingDone() = mutateSettings { repository.markOnboardingDone() }
    fun setAccentColor(colorName: String) = mutateSettings { repository.setAccentColor(colorName) }
    fun setLocaleCode(code: String) = mutateSettings { repository.setLocaleCode(code) }

    fun prepareBackupExport(onReady: (String) -> Unit) {
        execute {
            val json = repository.exportBackupJson()
            _uiState.update { it.copy(statusMessage = null) }
            onReady(json)
        }
    }

    fun prepareCrashLogsExport(
        deviceInfo: Map<String, Any>,
        onReady: (String) -> Unit,
    ) {
        execute {
            val json = repository.buildCrashLogsExportJson(deviceInfo)
            onReady(json)
        }
    }

    fun importBackupJson(json: String, onRestored: () -> Unit = {}) {
        execute {
            runCatching { repository.importBackupJson(json) }
                .onSuccess {
                    refresh()
                    onRestored()
                    _uiState.update { it.copy(statusMessage = "Backup restored cleanly.") }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(statusMessage = err.message ?: "Failed to restore backup.")
                    }
                }
        }
    }

    fun resetAllData(onReset: () -> Unit = {}) {
        execute {
            repository.resetAllData()
            refresh()
            onReset()
            _uiState.update { it.copy(statusMessage = "All Mindful settings & restrictions reset.") }
        }
    }

    fun setStatusMessage(message: String?) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun toggleExcludedApp(packageName: String) {
        execute {
            val updated = repository.toggleExcludedApp(packageName)
            _uiState.update { it.copy(excludedApps = updated) }
        }
    }

    fun triggerEmergencyPause() {
        execute {
            val success = repository.useEmergencyPass()
            val passes = repository.getRemainingEmergencyPasses()
            _uiState.update {
                it.copy(
                    remainingEmergencyPasses = passes,
                    emergencyMessage = if (success) {
                        "Emergency pause activated for 5 minutes ($passes passes left)."
                    } else {
                        "Unable to activate emergency pause (no passes left or tracker inactive)."
                    },
                )
            }
        }
    }

    fun clearCrashLogs() {
        execute {
            repository.clearCrashLogs()
            _uiState.update { it.copy(crashLogs = emptyList()) }
        }
    }

    fun dispose() {
        ioExecutor.shutdown()
    }

    private fun mutateSettings(action: () -> MindfulSettingsEntity) {
        execute {
            val updated = action()
            _uiState.update { it.copy(settings = updated) }
        }
    }

    private fun execute(block: () -> Unit) {
        if (runImmediately) block() else ioExecutor.execute(block)
    }
}
