package com.mindful.android.data.repository

import com.mindful.android.MindfulCoreController
import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting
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
    private val onHardBlockChanged: (() -> Unit)? = null,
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

    fun toggleBlockNsfwSites(
        controls: ParentalControlsEntity = ParentalControlsEntity(),
        nowMs: Long = System.currentTimeMillis(),
    ): WellbeingEntity {
        val current = loadWellbeing()
        if (current.blockNsfwSites &&
            (HardBlockPolicy.isActive(current.nsfwHardBlockUntilMs, nowMs) ||
                HardBlockPolicy.isSettingLocked(controls, HardLockedSetting.WEBSITE_BLOCKING, nowMs))
        ) {
            return current
        }
        return saveAndSync(current.copy(blockNsfwSites = !current.blockNsfwSites))
    }

    fun lockNsfwSitesForDays(
        days: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): WellbeingEntity {
        val current = loadWellbeing()
        val requested = HardBlockPolicy.computeUntilMs(days, nowMs)
        val merged = HardBlockPolicy.mergeMonotonic(current.nsfwHardBlockUntilMs, requested, nowMs)
        return saveAndSync(
            current.copy(
                blockNsfwSites = true,
                nsfwHardBlockUntilMs = merged,
            ),
        )
    }

    /**
     * Parses, normalizes, and adds a website host to [WellbeingEntity.blockedWebsites] with an
     * optional multi-day hard block. Returns the normalized host if added, or null if invalid or
     * already present.
     */
    fun addBlockedWebsite(
        rawInput: String,
        hardBlockDays: Int = 0,
        nowMs: Long = System.currentTimeMillis(),
    ): String? {
        val host = normalizeHost(rawInput) ?: return null
        val current = loadWellbeing()
        if (host in current.blockedWebsites) return null

        val nextHardBlocks = if (hardBlockDays > 0) {
            val requested = HardBlockPolicy.computeUntilMs(hardBlockDays, nowMs)
            current.siteHardBlockUntilMs + (host to requested)
        } else {
            current.siteHardBlockUntilMs
        }
        saveAndSync(
            current.copy(
                blockedWebsites = current.blockedWebsites + host,
                siteHardBlockUntilMs = nextHardBlocks,
            ),
        )
        return host
    }

    fun lockWebsiteForDays(
        host: String,
        days: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): WellbeingEntity {
        val current = loadWellbeing()
        if (host !in current.blockedWebsites) return current
        val requested = HardBlockPolicy.computeUntilMs(days, nowMs)
        val merged = HardBlockPolicy.mergeMonotonic(current.siteHardBlockUntilMs[host] ?: 0L, requested, nowMs)
        val nextMap = if (merged > 0L) {
            current.siteHardBlockUntilMs + (host to merged)
        } else {
            current.siteHardBlockUntilMs
        }
        return saveAndSync(current.copy(siteHardBlockUntilMs = nextMap))
    }

    fun removeBlockedWebsite(
        host: String,
        controls: ParentalControlsEntity = ParentalControlsEntity(),
        nowMs: Long = System.currentTimeMillis(),
    ): WellbeingEntity {
        val current = loadWellbeing()
        if (host !in current.blockedWebsites) return current
        val hostUntil = current.siteHardBlockUntilMs[host] ?: 0L
        if (HardBlockPolicy.isActive(hostUntil, nowMs) ||
            HardBlockPolicy.isSettingLocked(controls, HardLockedSetting.WEBSITE_BLOCKING, nowMs)
        ) {
            return current
        }
        return saveAndSync(
            current.copy(
                blockedWebsites = current.blockedWebsites.filterNot { it == host },
                siteHardBlockUntilMs = current.siteHardBlockUntilMs - host,
            ),
        )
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
        onHardBlockChanged?.invoke()
        return entity
    }
}
