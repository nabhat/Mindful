package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeCrashLogDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.enums.AppThemeMode
import com.mindful.android.enums.DefaultHomeTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SettingsRepositoryTest {

    private lateinit var uniqueConfigDao: FakeUniqueConfigDao
    private lateinit var crashLogDao: FakeCrashLogDao
    private var syncedExcludedJson: String? = null
    private var crashJson = "[]"
    private var emergencyActivatedCount = 0

    private lateinit var repository: SettingsRepository

    @Before
    fun setUp() {
        uniqueConfigDao = FakeUniqueConfigDao()
        crashLogDao = FakeCrashLogDao()
        syncedExcludedJson = null
        crashJson = "[]"
        emergencyActivatedCount = 0

        repository = SettingsRepository(
            uniqueConfigDao = uniqueConfigDao,
            crashLogDao = crashLogDao,
            pendingCrashLogStore = object : PendingCrashLogStore {
                override fun readCrashLogsJson(): String = crashJson
                override fun clearCrashLogs() {
                    crashJson = "[]"
                }
            },
            settingsSyncTarget = object : SettingsServiceTarget {
                override fun updateExcludedAppsJson(json: String) {
                    syncedExcludedJson = json
                }

                override fun activateEmergencyPause(): Boolean {
                    emergencyActivatedCount++
                    return true
                }
            },
        )
    }

    @Test
    fun settingsUpdatesAndExcludedApps_persistAndSyncToController() {
        repository.setThemeMode(AppThemeMode.DARK)
        repository.toggleAmoledDark()
        repository.toggleDynamicColors()
        repository.setDefaultHomeTab(DefaultHomeTab.STATISTICS)
        repository.setUsageHistoryWeeks(8)
        repository.toggleExcludedApp("com.android.settings")

        val loaded = repository.loadSettings()
        assertEquals(AppThemeMode.DARK, loaded.themeMode)
        assertTrue(loaded.useAmoledDark)
        assertTrue(loaded.useDynamicColors)
        assertEquals(DefaultHomeTab.STATISTICS, loaded.defaultHomeTab)
        assertEquals(8, loaded.usageHistoryWeeks)
        assertEquals(listOf("com.android.settings"), repository.loadExcludedApps())
        assertEquals("""["com.android.settings"]""", syncedExcludedJson)
        assertFalse(loaded.isOnboardingDone)

        val completed = repository.markOnboardingDone()
        assertTrue(completed.isOnboardingDone)
        assertTrue(repository.loadSettings().isOnboardingDone)
    }

    @Test
    fun emergencyPasses_resetAfterMidnightConsumeThreeTimesThenReject() {
        val tz = TimeZone.getTimeZone("UTC")
        val yesterdayMs = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 1, 22, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val todayMs = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 2, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Exhausted yesterday -> resets to 3 today
        uniqueConfigDao.saveMindfulSettings(
            repository.loadSettings().copy(leftEmergencyPasses = 0, lastEmergencyUsedMs = yesterdayMs)
        )

        assertEquals(3, repository.getRemainingEmergencyPasses(nowMs = todayMs, timeZone = tz))

        assertTrue(repository.useEmergencyPass(nowMs = todayMs, timeZone = tz))
        assertTrue(repository.useEmergencyPass(nowMs = todayMs + 1_000L, timeZone = tz))
        assertTrue(repository.useEmergencyPass(nowMs = todayMs + 2_000L, timeZone = tz))
        assertFalse(repository.useEmergencyPass(nowMs = todayMs + 3_000L, timeZone = tz))

        assertEquals(3, emergencyActivatedCount)
        assertEquals(0, repository.getRemainingEmergencyPasses(nowMs = todayMs + 3_000L, timeZone = tz))
    }

    @Test
    fun crashLogs_importsFromPendingStoreAndClearsBoth() {
        crashJson = """[{"appVersion":"1.2.0","timeStamp":1700000000000,"error":"Boom","stackTrace":"at X"}]"""

        val logs = repository.loadCrashLogs()
        assertEquals(1, logs.size)
        assertEquals("Boom", logs.first().error)
        assertEquals("[]", crashJson)

        repository.clearCrashLogs()
        assertTrue(repository.loadCrashLogs().isEmpty())
    }
}
