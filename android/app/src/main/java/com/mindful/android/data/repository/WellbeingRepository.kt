package com.mindful.android.data.repository

import com.mindful.android.MindfulCoreController
import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.utils.Utils

interface WellbeingServiceTarget {
    fun updateWellBeingSettingsJson(json: String)
}

class ControllerWellbeingServiceTarget(
    private val controller: MindfulCoreController,
) : WellbeingServiceTarget {
    override fun updateWellBeingSettingsJson(json: String) =
        controller.updateWellBeingSettingsJson(json)
}

/**
 * Manages shorts blocking, daily shorts allowance, and blocked/NSFW website lists.
 */
class WellbeingRepository(
    private val uniqueConfigDao: UniqueConfigDao,
    private val serviceTarget: WellbeingServiceTarget,
) {
    fun loadWellbeing(): WellbeingEntity =
        uniqueConfigDao.loadWellbeing() ?: WellbeingEntity()

    fun toggleBlockedFeature(feature: PlatformFeatures): WellbeingEntity {
        val current = loadWellbeing()
        val nextFeatures = if (feature in current.blockedFeatures) {
            current.blockedFeatures.filterNot { it == feature }
        } else {
            current.blockedFeatures + feature
        }
        return saveAndSync(current.copy(blockedFeatures = nextFeatures))
    }

    fun setAllowedShortsTimeSec(timeSec: Int): WellbeingEntity {
        val normalized = if (timeSec > 0) timeSec else -1
        return saveAndSync(loadWellbeing().copy(allowedShortsTimeSec = normalized))
    }

    fun toggleBlockNsfwSites(): WellbeingEntity {
        val current = loadWellbeing()
        return saveAndSync(current.copy(blockNsfwSites = !current.blockNsfwSites))
    }

    /**
     * Parses, normalizes, and adds a website host to [WellbeingEntity.blockedWebsites].
     * Returns the normalized host if added, or null if invalid or already present.
     */
    fun addBlockedWebsite(rawInput: String): String? {
        val host = normalizeHost(rawInput) ?: return null
        val current = loadWellbeing()
        if (host in current.blockedWebsites) return null

        saveAndSync(current.copy(blockedWebsites = current.blockedWebsites + host))
        return host
    }

    fun removeBlockedWebsite(host: String): WellbeingEntity {
        val current = loadWellbeing()
        if (host !in current.blockedWebsites) return current
        return saveAndSync(current.copy(blockedWebsites = current.blockedWebsites.filterNot { it == host }))
    }

    /**
     * Parses, normalizes, and permanently adds a host to [WellbeingEntity.nsfwWebsites].
     * Returns the normalized host if added, or null if invalid or already present.
     */
    fun addNsfwWebsite(rawInput: String): String? {
        val host = normalizeHost(rawInput) ?: return null
        val current = loadWellbeing()
        if (host in current.nsfwWebsites) return null

        saveAndSync(current.copy(nsfwWebsites = current.nsfwWebsites + host))
        return host
    }

    private fun normalizeHost(rawInput: String): String? {
        val trimmed = rawInput.trim().lowercase()
        if (trimmed.isEmpty()) return null
        val parsed = Utils.parseHostNameFromUrl(trimmed)?.trim()?.lowercase()
        return parsed?.takeIf { it.isNotEmpty() && !it.contains(' ') }
    }

    private fun saveAndSync(entity: WellbeingEntity): WellbeingEntity {
        uniqueConfigDao.saveWellbeing(entity)
        serviceTarget.updateWellBeingSettingsJson(entity.toServiceJson())
        return entity
    }
}
