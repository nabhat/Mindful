package com.mindful.android.data.repository

import com.mindful.android.data.local.FakeAppRestrictionDao
import com.mindful.android.data.local.FakeRestrictionGroupDao
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.RestrictionGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RestrictionGroupsRepositoryTest {

    private lateinit var groupDao: FakeRestrictionGroupDao
    private lateinit var appRestrictionDao: FakeAppRestrictionDao
    private var syncedGroups: Map<Int, RestrictionGroup> = emptyMap()
    private var syncedRestrictions: Map<String, AppRestriction> = emptyMap()
    private lateinit var repository: RestrictionGroupsRepository

    @Before
    fun setUp() {
        groupDao = FakeRestrictionGroupDao()
        appRestrictionDao = FakeAppRestrictionDao()
        syncedGroups = emptyMap()
        syncedRestrictions = emptyMap()

        repository = RestrictionGroupsRepository(
            groupDao = groupDao,
            appRestrictionDao = appRestrictionDao,
            syncTarget = object : GroupsServiceSyncTarget {
                override fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>) {
                    syncedRestrictions = restrictions
                }

                override fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>) {
                    syncedGroups = groups
                }
            },
        )
    }

    @Test
    fun createUpdateAndDeleteGroup_updatesMemberAppRestrictionsAndSyncsTracker() {
        appRestrictionDao.upsert(AppRestrictionEntity(appPackage = "com.instagram", timerSec = 0))
        appRestrictionDao.upsert(AppRestrictionEntity(appPackage = "com.youtube", timerSec = 600))

        val created = repository.createGroup(
            groupName = "Social",
            timerSec = 1800,
            activePeriodStart = 1320,
            activePeriodEnd = 420,
            distractingApps = listOf("com.instagram", "com.youtube"),
        )

        assertEquals(540, created.periodDurationInMins)
        assertEquals(1, syncedGroups.size)
        assertEquals(created.id, appRestrictionDao.fetchAll().first { it.appPackage == "com.instagram" }.associatedGroupId)
        assertEquals(created.id, syncedRestrictions["com.instagram"]?.associatedGroupId)

        // Update group to remove com.youtube and add com.reddit
        val updated = repository.updateGroup(
            created.copy(
                groupName = "Social Media",
                distractingApps = listOf("com.instagram", "com.reddit"),
            )
        )
        assertEquals("Social Media", updated.groupName)
        assertNull(appRestrictionDao.fetchAll().first { it.appPackage == "com.youtube" }.associatedGroupId)
        assertEquals(created.id, appRestrictionDao.fetchAll().first { it.appPackage == "com.reddit" }.associatedGroupId)

        // Delete group clears associatedGroupId from remaining apps
        repository.deleteGroup(created.id)
        assertTrue(groupDao.fetchAll().isEmpty())
        assertTrue(syncedGroups.isEmpty())
        assertNull(appRestrictionDao.fetchAll().first { it.appPackage == "com.instagram" }.associatedGroupId)
        assertNull(appRestrictionDao.fetchAll().first { it.appPackage == "com.reddit" }.associatedGroupId)
    }

    @Test
    fun syncGroups_excludesGroupsWithoutTimerPeriodOrApps() {
        repository.createGroup(
            groupName = "EmptyTimer",
            timerSec = 0,
            activePeriodStart = 0,
            activePeriodEnd = 0,
            distractingApps = listOf("com.instagram"),
        )
        assertTrue(syncedGroups.isEmpty())
    }
}
