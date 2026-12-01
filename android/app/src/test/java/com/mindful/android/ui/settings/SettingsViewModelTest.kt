package com.mindful.android.ui.settings

import com.mindful.android.data.local.FakeCrashLogDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.data.repository.PendingCrashLogStore
import com.mindful.android.data.repository.SettingsRepository
import com.mindful.android.data.repository.SettingsServiceTarget
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsViewModelTest {

    @Test
    fun settingsViewModel_updatesThemeExcludedAppsEmergencyPassAndCrashLogs() {
        var crashJson = """[{"appVersion":"1.2.0","timeStamp":100,"error":"Err","stackTrace":"st"}]"""
        var emergencyTriggered = false

        val repo = SettingsRepository(
            uniqueConfigDao = FakeUniqueConfigDao(),
            crashLogDao = FakeCrashLogDao(),
            pendingCrashLogStore = object : PendingCrashLogStore {
                override fun readCrashLogsJson(): String = crashJson
                override fun clearCrashLogs() {
                    crashJson = "[]"
                }
            },
            settingsSyncTarget = object : SettingsServiceTarget {
                override fun updateExcludedAppsJson(json: String) {}
                override fun activateEmergencyPause(): Boolean {
                    emergencyTriggered = true
                    return true
                }
            },
        )

        val vm = SettingsViewModel(
            repository = repo,
            appVersionProvider = { "1.2.0" },
            runImmediately = true,
        )

        assertEquals(1, vm.uiState.value.crashLogs.size)
        assertEquals("1.2.0", vm.uiState.value.appVersion)

        vm.setThemeMode(AppThemeMode.DARK)
        vm.toggleAmoledDark()
        vm.setDefaultHomeTab(DefaultHomeTab.BEDTIME)
        vm.toggleExcludedApp("com.launcher")
        vm.triggerEmergencyPause()

        assertEquals(AppThemeMode.DARK, vm.uiState.value.settings.themeMode)
        assertTrue(vm.uiState.value.settings.useAmoledDark)
        assertEquals(DefaultHomeTab.BEDTIME, vm.uiState.value.settings.defaultHomeTab)
        assertEquals(listOf("com.launcher"), vm.uiState.value.excludedApps)
        assertTrue(emergencyTriggered)
        assertEquals(2, vm.uiState.value.remainingEmergencyPasses)

        vm.clearCrashLogs()
        assertTrue(vm.uiState.value.crashLogs.isEmpty())

        assertFalse(vm.uiState.value.settings.isOnboardingDone)
        vm.markOnboardingDone()
        assertTrue(vm.uiState.value.settings.isOnboardingDone)
    }
}
