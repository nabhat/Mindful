package com.mindful.android.domain.parental

import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.ui.auth.AuthAvailability
import com.mindful.android.ui.auth.AuthGateState
import com.mindful.android.ui.auth.ProtectedAccessController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InvincibleAndAuthGateTest {

    @Test
    fun invincibleLockPolicy_locksOnlyActiveIncludedLimitsOutsideWindow() {
        val controls = ParentalControlsEntity(
            isInvincibleModeOn = true,
            invincibleWindowTime = 540, // 09:00..09:10
            includeAppsTimer = true,
            includeAppsLaunchLimit = true,
            includeGroupsTimer = true,
            includeShortsTimer = true,
            includeBedtimeSchedule = true,
        )

        val outsideTod = 800
        val insideTod = 545

        // Unset app limits remain editable so user can still add new limits
        assertFalse(InvincibleLockPolicy.isAppTimerLocked(AppRestrictionEntity("com.a", timerSec = 0), controls, outsideTod))
        assertFalse(InvincibleLockPolicy.isAppLaunchLimitLocked(AppRestrictionEntity("com.a", launchLimit = 0), controls, outsideTod))

        // Active limits are locked outside the 10m window, unlocked inside
        val activeApp = AppRestrictionEntity("com.a", timerSec = 900, launchLimit = 5)
        assertTrue(InvincibleLockPolicy.isAppTimerLocked(activeApp, controls, outsideTod))
        assertTrue(InvincibleLockPolicy.isAppLaunchLimitLocked(activeApp, controls, outsideTod))
        assertFalse(InvincibleLockPolicy.isAppTimerLocked(activeApp, controls, insideTod))

        // Active group timer locked outside window
        val activeGroup = RestrictionGroupEntity(id = 1, timerSec = 1800)
        assertTrue(InvincibleLockPolicy.isGroupTimerLocked(activeGroup, controls, outsideTod))
        assertFalse(InvincibleLockPolicy.isGroupTimerLocked(activeGroup, controls, insideTod))

        // Shorts timer locked only when a limit/block is configured (allowedShortsTimeSec != 30*60 or < 0 or blockedFeatures non-empty)
        val activeWellbeing = WellbeingEntity(allowedShortsTimeSec = 600)
        assertTrue(InvincibleLockPolicy.isShortsTimerLocked(activeWellbeing, controls, outsideTod))
        assertFalse(InvincibleLockPolicy.isShortsTimerLocked(activeWellbeing, controls, insideTod))

        // Bedtime locked only when schedule is ON
        assertFalse(InvincibleLockPolicy.isBedtimeLocked(BedtimeScheduleEntity(isScheduleOn = false), controls, outsideTod))
        assertTrue(InvincibleLockPolicy.isBedtimeLocked(BedtimeScheduleEntity(isScheduleOn = true), controls, outsideTod))
        assertFalse(InvincibleLockPolicy.isBedtimeLocked(BedtimeScheduleEntity(isScheduleOn = true), controls, insideTod))
    }

    @Test
    fun invincibleLockPolicy_locksActiveAppPeriodOutsideWindow() {
        val controls = ParentalControlsEntity(
            isInvincibleModeOn = true,
            invincibleWindowTime = 540,
            includeAppsActivePeriod = true,
        )
        val noPeriod = AppRestrictionEntity("com.a", periodDurationInMins = 0)
        val withPeriod = AppRestrictionEntity(
            appPackage = "com.a",
            activePeriodStart = 480,
            activePeriodEnd = 1020,
            periodDurationInMins = 540,
        )

        assertFalse(InvincibleLockPolicy.isAppActivePeriodLocked(noPeriod, controls, nowTodMinutes = 800))
        assertTrue(InvincibleLockPolicy.isAppActivePeriodLocked(withPeriod, controls, nowTodMinutes = 800))
        assertFalse(InvincibleLockPolicy.isAppActivePeriodLocked(withPeriod, controls, nowTodMinutes = 545))
    }

    @Test
    fun protectedAccessController_requiresAuthWhenEnabledAndUnlocksOnSuccess() {
        var promptCount = 0
        val controller = ProtectedAccessController(
            initialProtectedAccess = true,
            availabilityProvider = { AuthAvailability.AVAILABLE },
            promptAction = { promptCount++ },
        )

        assertFalse(controller.state.value.isUnlocked)
        controller.requestUnlock()
        assertEquals(1, promptCount)

        controller.onAuthError("Cancelled")
        assertFalse(controller.state.value.isUnlocked)
        assertEquals("Cancelled", controller.state.value.errorMessage)

        controller.onAuthSucceeded()
        assertTrue(controller.state.value.isUnlocked)

        // When protectedAccess is turned off, gate immediately stays unlocked
        controller.onProtectedAccessChanged(false)
        assertTrue(controller.state.value == AuthGateState(isProtected = false, isUnlocked = true))
    }

    @Test
    fun protectedAccessController_blocksEnablingIfNoDeviceLockAvailable() {
        val controller = ProtectedAccessController(
            initialProtectedAccess = false,
            availabilityProvider = { AuthAvailability.NONE_ENROLLED },
            promptAction = {},
        )

        var toggled = false
        controller.requestToggleProtectedAccess(
            currentlyProtected = false,
            onAuthorized = { toggled = true },
        )
        assertFalse(toggled)
        assertEquals("Set up a device screen lock or biometric first.", controller.state.value.errorMessage)
    }
}
