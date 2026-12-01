package com.mindful.android.ui.controls

import com.mindful.android.data.local.FakeAppRestrictionDao
import com.mindful.android.data.local.FakeRestrictionGroupDao
import com.mindful.android.data.local.FakeUniqueConfigDao
import com.mindful.android.data.repository.GroupsServiceSyncTarget
import com.mindful.android.data.repository.ParentalControlsRepository
import com.mindful.android.data.repository.RestrictionGroupsRepository
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.RestrictionGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlsViewModelsTest {

    @Test
    fun restrictionGroupsViewModel_createsUpdatesAndDeletesGroups() {
        var lastGroupCount = 0
        val repo = RestrictionGroupsRepository(
            groupDao = FakeRestrictionGroupDao(),
            appRestrictionDao = FakeAppRestrictionDao(),
            syncTarget = object : GroupsServiceSyncTarget {
                override fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>) {}
                override fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>) {
                    lastGroupCount = groups.size
                }
            },
        )

        val vm = RestrictionGroupsViewModel(repository = repo, runImmediately = true)
        vm.createGroup(
            groupName = "Games",
            timerSec = 1200,
            activePeriodStart = 0,
            activePeriodEnd = 0,
            distractingApps = listOf("com.game.one"),
        )

        assertEquals(1, vm.uiState.value.groups.size)
        assertEquals(1, lastGroupCount)

        val group = vm.uiState.value.groups.first()
        vm.updateGroup(group.copy(timerSec = 2400))
        assertEquals(2400, vm.uiState.value.groups.first().timerSec)

        vm.deleteGroup(group.id)
        assertTrue(vm.uiState.value.groups.isEmpty())
        assertEquals(0, lastGroupCount)
    }

    @Test
    fun parentalControlsViewModel_updatesWindowFlagsAndDisablesAdminCallback() {
        var adminDisabled = false
        val repo = ParentalControlsRepository(FakeUniqueConfigDao())
        val vm = ParentalControlsViewModel(
            repository = repo,
            isAdminGrantedProvider = { true },
            requestAdminPermissionAction = {},
            disableAdminAction = { adminDisabled = true },
            runImmediately = true,
        )

        assertTrue(vm.uiState.value.isAdminGranted)
        vm.toggleInvincibleMode()
        vm.setInvincibleWindowTime(900)
        vm.toggleIncludeShortsTimer()

        assertTrue(vm.uiState.value.controls.isInvincibleModeOn)
        assertEquals(900, vm.uiState.value.controls.invincibleWindowTime)
        assertTrue(vm.uiState.value.controls.includeShortsTimer)

        vm.disableAdmin()
        assertTrue(adminDisabled)
    }
}
