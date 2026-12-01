package com.mindful.android.data.repository

import com.mindful.android.MindfulCoreController
import com.mindful.android.core.RestrictionSyncPlanner
import com.mindful.android.data.local.dao.AppRestrictionDao
import com.mindful.android.data.local.dao.RestrictionGroupDao
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.models.AppRestriction
import com.mindful.android.models.RestrictionGroup

interface GroupsServiceSyncTarget {
    fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>)
    fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>)
}

class ControllerGroupsServiceSyncTarget(
    private val controller: MindfulCoreController,
) : GroupsServiceSyncTarget {
    override fun updateAppRestrictions(restrictions: HashMap<String, AppRestriction>) =
        controller.updateAppRestrictions(restrictions)

    override fun updateRestrictionGroups(groups: HashMap<Int, RestrictionGroup>) =
        controller.updateRestrictionGroups(groups)
}

/**
 * Manages shared-limit restriction groups and keeps member apps' [associatedGroupId] in sync.
 */
class RestrictionGroupsRepository(
    private val groupDao: RestrictionGroupDao,
    private val appRestrictionDao: AppRestrictionDao,
    private val syncTarget: GroupsServiceSyncTarget,
) {
    fun loadGroups(): List<RestrictionGroupEntity> = groupDao.fetchAll()

    fun createGroup(
        groupName: String,
        timerSec: Int,
        activePeriodStart: Int,
        activePeriodEnd: Int,
        distractingApps: List<String>,
    ): RestrictionGroupEntity {
        val periodDuration = computePeriodDuration(activePeriodStart, activePeriodEnd)
        val draft = RestrictionGroupEntity(
            groupName = groupName.trim().ifEmpty { "Social" },
            timerSec = timerSec.coerceAtLeast(0),
            activePeriodStart = activePeriodStart,
            activePeriodEnd = activePeriodEnd,
            periodDurationInMins = periodDuration,
            distractingApps = distractingApps.distinct(),
        )
        val insertedId = groupDao.insert(draft).toInt()
        val created = draft.copy(id = insertedId)
        updateMemberAssociations(groupId = insertedId, targetPackages = created.distractingApps.toSet())
        syncAllToTracker()
        return created
    }

    fun updateGroup(group: RestrictionGroupEntity): RestrictionGroupEntity {
        val periodDuration = computePeriodDuration(group.activePeriodStart, group.activePeriodEnd)
        val updated = group.copy(
            groupName = group.groupName.trim().ifEmpty { "Social" },
            timerSec = group.timerSec.coerceAtLeast(0),
            periodDurationInMins = periodDuration,
            distractingApps = group.distractingApps.distinct(),
        )
        groupDao.update(updated)
        updateMemberAssociations(groupId = updated.id, targetPackages = updated.distractingApps.toSet())
        syncAllToTracker()
        return updated
    }

    fun deleteGroup(groupId: Int) {
        groupDao.deleteById(groupId)
        updateMemberAssociations(groupId = groupId, targetPackages = emptySet())
        syncAllToTracker()
    }

    private fun updateMemberAssociations(groupId: Int, targetPackages: Set<String>) {
        val existingByPkg = appRestrictionDao.fetchAll().associateBy { it.appPackage }
        val toUpsert = ArrayList<AppRestrictionEntity>()

        for ((pkg, entity) in existingByPkg) {
            if (entity.associatedGroupId == groupId && pkg !in targetPackages) {
                toUpsert.add(entity.copy(associatedGroupId = null))
            }
        }
        for (pkg in targetPackages) {
            val current = existingByPkg[pkg] ?: AppRestrictionEntity(appPackage = pkg)
            if (current.associatedGroupId != groupId) {
                toUpsert.add(current.copy(associatedGroupId = groupId))
            }
        }
        if (toUpsert.isNotEmpty()) {
            appRestrictionDao.upsertAll(toUpsert)
        }
    }

    private fun syncAllToTracker() {
        val partitioned = RestrictionSyncPlanner.partitionRestrictions(
            appRestrictionDao.fetchAll().map { it.toSyncRecord() }
        )
        val restrictionsMap = HashMap<String, AppRestriction>()
        partitioned.activeRestrictions.forEach { restrictionsMap[it.appPackage] = it }
        syncTarget.updateAppRestrictions(restrictionsMap)

        val groupsMap = HashMap<Int, RestrictionGroup>()
        groupDao.fetchAll()
            .filter { (it.timerSec > 0 || it.periodDurationInMins > 0) && it.distractingApps.isNotEmpty() }
            .forEach { groupsMap[it.id] = it.toModel() }
        syncTarget.updateRestrictionGroups(groupsMap)
    }

    private fun computePeriodDuration(startMinutes: Int, endMinutes: Int): Int {
        if (startMinutes == endMinutes) return 0
        val diff = endMinutes - startMinutes
        return if (diff >= 0) diff else (24 * 60 + diff)
    }
}
