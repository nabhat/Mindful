package com.mindful.android.ui.wellbeing

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting
import com.mindful.android.domain.parental.InvincibleLockPolicy
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.ui.theme.HardBlockConfirmDialog
import com.mindful.android.ui.theme.MindfulActionButton
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulLinearBar
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSearchField
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulSegmentedTabs
import com.mindful.android.ui.theme.MindfulTextField
import com.mindful.android.ui.theme.MindfulToggleRow
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.ui.theme.MindfulViewingHeader
import com.mindful.android.ui.theme.OneUiBottomDialog
import com.mindful.android.ui.theme.OneUiSwitchBar
import com.mindful.android.utils.DateTimeUtils

private sealed interface PendingWellbeingHardBlock {
    val label: String
    val days: Int

    data class AddSite(val rawInput: String, override val days: Int) : PendingWellbeingHardBlock {
        override val label: String = rawInput.trim()
    }

    data class LockExistingSite(val host: String, override val days: Int) : PendingWellbeingHardBlock {
        override val label: String = host
    }

    data class LockNsfw(override val days: Int) : PendingWellbeingHardBlock {
        override val label: String = "Adult / NSFW Website Filter"
    }
}

private val QUICK_SITE_PRESETS = listOf(
    "youtube.com",
    "instagram.com",
    "reddit.com",
    "x.com",
    "tiktok.com",
)

@Composable
fun WellbeingTab(
    state: WellbeingUiState,
    parentalControls: ParentalControlsEntity = ParentalControlsEntity(),
    isAdminGranted: Boolean = true,
    onRequestAdmin: () -> Unit = {},
    onToggleFeature: (PlatformFeatures) -> Unit,
    onSetAllowedShortsTimeSec: (Int) -> Unit,
    onToggleBlockNsfwSites: () -> Unit,
    onLockNsfwForDays: (Int) -> Unit = {},
    onAddWebsite: (rawInput: String, isNsfw: Boolean, hardBlockDays: Int) -> Unit,
    onLockWebsiteForDays: (host: String, days: Int) -> Unit = { _, _ -> },
    onRemoveBlockedWebsite: (String) -> Unit,
) {
    var sectionIndex by remember { mutableIntStateOf(0) }
    var urlInput by remember { mutableStateOf("") }
    var hardBlockDays by remember { mutableIntStateOf(0) }
    var pendingNsfwHost by remember { mutableStateOf<String?>(null) }
    var pendingHardBlock by remember { mutableStateOf<PendingWellbeingHardBlock?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        MindfulSegmentedTabs(
            labels = listOf("Short Content", "Websites"),
            selectedIndex = sectionIndex,
            onSelect = { sectionIndex = it },
        )

        if (sectionIndex == 0) {
            ShortsBlockingSection(
                state = state,
                isShortsLocked = InvincibleLockPolicy.isShortsTimerLocked(state.wellbeing, parentalControls),
                onToggleFeature = onToggleFeature,
                onSetAllowedShortsTimeSec = onSetAllowedShortsTimeSec,
            )
        } else {
            WebsitesBlockingSection(
                state = state,
                isWebsiteSettingsLocked = HardBlockPolicy.isSettingLocked(parentalControls, HardLockedSetting.WEBSITE_BLOCKING),
                urlInput = urlInput,
                hardBlockDays = hardBlockDays,
                onUrlInputChange = { urlInput = it },
                onSelectHardBlockDays = { hardBlockDays = it },
                onToggleBlockNsfwSites = onToggleBlockNsfwSites,
                onLockNsfwForDays = { days ->
                    pendingHardBlock = PendingWellbeingHardBlock.LockNsfw(days)
                },
                onAddNormalWebsite = {
                    if (hardBlockDays > 0) {
                        pendingHardBlock = PendingWellbeingHardBlock.AddSite(urlInput, hardBlockDays)
                    } else {
                        onAddWebsite(urlInput, false, 0)
                        urlInput = ""
                    }
                },
                onRequestAddNsfwWebsite = {
                    if (urlInput.isNotBlank()) {
                        pendingNsfwHost = urlInput
                    }
                },
                onLockWebsiteForDays = { host, days ->
                    pendingHardBlock = PendingWellbeingHardBlock.LockExistingSite(host, days)
                },
                onRemoveBlockedWebsite = onRemoveBlockedWebsite,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }

    pendingHardBlock?.let { action ->
        HardBlockConfirmDialog(
            targetLabel = action.label,
            days = action.days,
            isAdminGranted = isAdminGranted,
            onRequestAdmin = onRequestAdmin,
            onConfirm = {
                when (action) {
                    is PendingWellbeingHardBlock.AddSite -> {
                        onAddWebsite(action.rawInput, false, action.days)
                        urlInput = ""
                    }
                    is PendingWellbeingHardBlock.LockExistingSite ->
                        onLockWebsiteForDays(action.host, action.days)
                    is PendingWellbeingHardBlock.LockNsfw ->
                        onLockNsfwForDays(action.days)
                }
                pendingHardBlock = null
            },
            onDismiss = { pendingHardBlock = null },
        )
    }

    pendingNsfwHost?.let { candidate ->
        OneUiBottomDialog(onDismissRequest = { pendingNsfwHost = null }) {
            Text(
                text = "Mark Website as NSFW?",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Custom NSFW websites cannot be removed once added. Block \"$candidate\" permanently?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MindfulActionButton(
                    text = "Cancel",
                    onClick = { pendingNsfwHost = null },
                    filled = false,
                    modifier = Modifier.weight(1f),
                )
                MindfulActionButton(
                    text = "Block Permanently",
                    onClick = {
                        onAddWebsite(candidate, true, 0)
                        urlInput = ""
                        pendingNsfwHost = null
                    },
                    accent = MindfulTokens.RoseRed,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ShortsBlockingSection(
    state: WellbeingUiState,
    isShortsLocked: Boolean,
    onToggleFeature: (PlatformFeatures) -> Unit,
    onSetAllowedShortsTimeSec: (Int) -> Unit,
) {
    val allowedSec = state.wellbeing.allowedShortsTimeSec
    val shortsWatchedSec = (state.shortsScreenTimeMs / 1000L).toInt()

    MindfulViewingHeader(
        title = DateTimeUtils.secondsToTimeStr(shortsWatchedSec),
        subtitle = if (allowedSec < 0) {
            "Daily short-form video blocked immediately"
        } else {
            "Daily budget: ${DateTimeUtils.minutesToTimeStr(allowedSec / 60)}"
        },
        badge = "${state.wellbeing.blockedFeatures.size} Platforms Blocked",
        badgeColor = if (isShortsLocked) MindfulTokens.RoseRed else MindfulTokens.AmberYellow,
    )

    if (allowedSec > 0) {
        MindfulLinearBar(
            progress = shortsWatchedSec.toFloat() / allowedSec.toFloat(),
            color = if (shortsWatchedSec >= allowedSec) MindfulTokens.RoseRed else MindfulTokens.AmberYellow,
            height = 6.dp,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }

    if (isShortsLocked) {
        MindfulPillBadge(
            text = "Shorts settings protected by Invincible Mode",
            color = MindfulTokens.RoseRed,
        )
    }

    MindfulSectionHeader(title = "Daily Allowance")
    MindfulCard {
        val presetsMin = listOf(0, 5, 15, 30, 60)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presetsMin.forEach { mins ->
                val targetSec = if (mins == 0) -1 else mins * 60
                MindfulChip(
                    label = if (mins == 0) "Block (0m)" else DateTimeUtils.minutesToTimeStr(mins),
                    selected = allowedSec == targetSec,
                    onClick = { onSetAllowedShortsTimeSec(mins * 60) },
                    enabled = !isShortsLocked,
                )
            }
        }
    }

    MindfulSectionHeader(title = "Blocked Platforms")
    MindfulGroupedBlock {
        PlatformFeatures.entries.forEachIndexed { index, feature ->
            val enabled = feature in state.wellbeing.blockedFeatures
            MindfulToggleRow(
                title = feature.displayTitle(),
                checked = enabled,
                enabled = !isShortsLocked,
                onCheckedChange = { onToggleFeature(feature) },
            )
            if (index < PlatformFeatures.entries.lastIndex) {
                MindfulInsetDivider()
            }
        }
    }
}

@Composable
private fun WebsitesBlockingSection(
    state: WellbeingUiState,
    isWebsiteSettingsLocked: Boolean,
    urlInput: String,
    hardBlockDays: Int,
    onUrlInputChange: (String) -> Unit,
    onSelectHardBlockDays: (Int) -> Unit,
    onToggleBlockNsfwSites: () -> Unit,
    onLockNsfwForDays: (Int) -> Unit,
    onAddNormalWebsite: () -> Unit,
    onRequestAddNsfwWebsite: () -> Unit,
    onLockWebsiteForDays: (host: String, days: Int) -> Unit,
    onRemoveBlockedWebsite: (String) -> Unit,
) {
    var siteSearchQuery by remember { mutableStateOf("") }
    val isNsfwHardLocked = HardBlockPolicy.isActive(state.wellbeing.nsfwHardBlockUntilMs)
    val nsfwSwitchDisabled = state.wellbeing.blockNsfwSites && (isNsfwHardLocked || isWebsiteSettingsLocked)
    val availablePresets = remember(state.wellbeing.blockedWebsites) {
        val blockedSet = state.wellbeing.blockedWebsites.toSet()
        QUICK_SITE_PRESETS.filter { it !in blockedSet }
    }
    val filteredWebsites = remember(state.wellbeing.blockedWebsites, siteSearchQuery) {
        val q = siteSearchQuery.trim().lowercase()
        if (q.isEmpty()) {
            state.wellbeing.blockedWebsites
        } else {
            state.wellbeing.blockedWebsites.filter { it.lowercase().contains(q) }
        }
    }

    MindfulViewingHeader(
        title = "${state.wellbeing.blockedWebsites.size} Blocked Sites",
        subtitle = if (state.wellbeing.blockNsfwSites) "Adult / NSFW filter active" else "Custom domain & DNS filtering",
        badge = if (isWebsiteSettingsLocked) "Settings Locked" else "Web Guard",
        badgeColor = if (isWebsiteSettingsLocked) MindfulTokens.RoseRed else MaterialTheme.colorScheme.primary,
    )

    MindfulSectionHeader(title = "Adult Filter")
    OneUiSwitchBar(
        title = if (state.wellbeing.blockNsfwSites) {
            if (isNsfwHardLocked) {
                "Adult Filter On • ${HardBlockPolicy.formatRemaining(state.wellbeing.nsfwHardBlockUntilMs)}"
            } else {
                "Adult Filter On"
            }
        } else {
            "Adult Filter Off"
        },
        checked = state.wellbeing.blockNsfwSites,
        enabled = !nsfwSwitchDisabled,
        onCheckedChange = { if (!nsfwSwitchDisabled) onToggleBlockNsfwSites() },
    )
    if (!isNsfwHardLocked) {
        MindfulActionButton(
            text = "Hard-Lock NSFW Filter (7 Days)",
            onClick = { onLockNsfwForDays(7) },
            filled = false,
            accent = MindfulTokens.RoseRed,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    MindfulSectionHeader(title = "Add Blocked Website")
    MindfulCard {
        MindfulTextField(
            value = urlInput,
            onValueChange = onUrlInputChange,
            label = "Domain or URL",
            placeholder = "e.g. reddit.com",
        )

        if (availablePresets.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Quick fill:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                availablePresets.forEach { preset ->
                    MindfulChip(
                        label = preset,
                        selected = urlInput.equals(preset, ignoreCase = true),
                        onClick = { onUrlInputChange(preset) },
                    )
                }
            }
        }

        MindfulInsetDivider()

        Text(
            text = "Hard Block Duration",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(0, 1, 3, 7, 14, 30).forEach { days ->
                MindfulChip(
                    label = if (days == 0) "Flexible" else "${days}d Hard",
                    selected = hardBlockDays == days,
                    onClick = { onSelectHardBlockDays(days) },
                    accent = if (days > 0) MindfulTokens.RoseRed else MaterialTheme.colorScheme.primary,
                )
            }
        }

        state.lastWebsiteMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MindfulActionButton(
                text = if (hardBlockDays > 0) "Hard Block ${hardBlockDays}d" else "Block Site",
                onClick = onAddNormalWebsite,
                accent = if (hardBlockDays > 0) MindfulTokens.RoseRed else MaterialTheme.colorScheme.primary,
                enabled = urlInput.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
            MindfulActionButton(
                text = "Mark NSFW",
                onClick = onRequestAddNsfwWebsite,
                filled = false,
                enabled = urlInput.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }
    }

    MindfulSectionHeader(
        title = "Blocked Websites (${state.wellbeing.blockedWebsites.size})",
    )
    if (isWebsiteSettingsLocked && state.wellbeing.blockedWebsites.isNotEmpty()) {
        Text(
            text = "Removal is locked while Website Blocker Settings Hard-Lock is active.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }

    if (state.wellbeing.blockedWebsites.isEmpty()) {
        MindfulCard {
            Text(
                text = "No custom blocked websites yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        MindfulSearchField(
            query = siteSearchQuery,
            onQueryChange = { siteSearchQuery = it },
            placeholder = "Filter blocked websites...",
        )
        if (filteredWebsites.isEmpty()) {
            MindfulCard {
                Text(
                    text = "No blocked websites match \"$siteSearchQuery\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            MindfulGroupedBlock {
                filteredWebsites.forEachIndexed { index, host ->
                    val hostUntil = state.wellbeing.siteHardBlockUntilMs[host] ?: 0L
                    val hostLocked = HardBlockPolicy.isActive(hostUntil)
                    val removalBlocked = hostLocked || isWebsiteSettingsLocked
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = host,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (hostLocked) {
                                MindfulPillBadge(
                                    text = HardBlockPolicy.formatRemaining(hostUntil),
                                    color = MindfulTokens.RoseRed,
                                )
                            }
                        }
                        if (!hostLocked) {
                            MindfulChip(
                                label = "Lock 7d",
                                selected = false,
                                onClick = { onLockWebsiteForDays(host, 7) },
                                accent = MindfulTokens.RoseRed,
                            )
                        }
                        if (!removalBlocked) {
                            MindfulChip(
                                label = "Remove",
                                selected = false,
                                onClick = { onRemoveBlockedWebsite(host) },
                            )
                        }
                    }
                    if (index < filteredWebsites.lastIndex) {
                        MindfulInsetDivider()
                    }
                }
            }
        }
    }

    if (state.wellbeing.nsfwWebsites.isNotEmpty()) {
        MindfulSectionHeader(title = "Custom NSFW Websites (${state.wellbeing.nsfwWebsites.size})")
        MindfulGroupedBlock {
            state.wellbeing.nsfwWebsites.forEachIndexed { index, host ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(host, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    MindfulPillBadge(text = "Locked", color = MindfulTokens.RoseRed)
                }
                if (index < state.wellbeing.nsfwWebsites.lastIndex) {
                    MindfulInsetDivider()
                }
            }
        }
    }
}

private fun PlatformFeatures.displayTitle(): String = when (this) {
    PlatformFeatures.INSTAGRAM_REELS -> "Instagram Reels"
    PlatformFeatures.INSTAGRAM_EXPLORE -> "Instagram Explore"
    PlatformFeatures.SNAPCHAT_SPOTLIGHT -> "Snapchat Spotlight"
    PlatformFeatures.SNAPCHAT_DISCOVER -> "Snapchat Discover"
    PlatformFeatures.FACEBOOK_REELS -> "Facebook Reels"
    PlatformFeatures.REDDIT_SHORTS -> "Reddit Shorts"
    PlatformFeatures.YOUTUBE_SHORTS -> "YouTube Shorts"
}
