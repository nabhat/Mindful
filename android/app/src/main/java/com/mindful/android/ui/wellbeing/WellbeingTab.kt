package com.mindful.android.ui.wellbeing

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting
import com.mindful.android.domain.parental.InvincibleLockPolicy
import com.mindful.android.enums.PlatformFeatures
import com.mindful.android.ui.theme.HardBlockConfirmDialog
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSearchField
import com.mindful.android.ui.theme.MindfulSegmentedTabs
import com.mindful.android.ui.theme.MindfulTokens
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
        AlertDialog(
            onDismissRequest = { pendingNsfwHost = null },
            title = { Text("Mark Website as NSFW?") },
            text = {
                Text("Custom NSFW websites cannot be removed once added. Block \"$candidate\" permanently?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddWebsite(candidate, true, 0)
                        urlInput = ""
                        pendingNsfwHost = null
                    },
                ) {
                    Text("Block Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingNsfwHost = null }) {
                    Text("Cancel")
                }
            },
        )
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

    if (isShortsLocked) {
        Text(
            text = "Shorts allowance and platform locks are protected by Invincible Mode.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Today's Short Content",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = DateTimeUtils.secondsToTimeStr(shortsWatchedSec),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (allowedSec < 0) {
                    "Daily allowance: Block immediately"
                } else {
                    "Daily allowance: ${DateTimeUtils.minutesToTimeStr(allowedSec / 60)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    Text("Daily Allowance", style = MaterialTheme.typography.titleSmall)
    val presetsMin = listOf(0, 5, 15, 30, 60)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        presetsMin.forEach { mins ->
            val targetSec = if (mins == 0) -1 else mins * 60
            FilterChip(
                selected = allowedSec == targetSec,
                onClick = { onSetAllowedShortsTimeSec(mins * 60) },
                enabled = !isShortsLocked,
                label = {
                    Text(if (mins == 0) "Block (0m)" else DateTimeUtils.minutesToTimeStr(mins))
                },
            )
        }
    }

    Text("Blocked Platforms", style = MaterialTheme.typography.titleSmall)
    PlatformFeatures.entries.forEach { feature ->
        val enabled = feature in state.wellbeing.blockedFeatures
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = feature.displayTitle(),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = { onToggleFeature(feature) },
                    enabled = !isShortsLocked,
                )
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

    if (isWebsiteSettingsLocked) {
        MindfulPillBadge(
            text = "WEBSITE BLOCKER LOCKED BY SETTINGS HARD-LOCK",
            color = MindfulTokens.RoseRed,
        )
    }

    MindfulCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Block Adult / NSFW Websites",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Filters built-in adult domains and custom NSFW entries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isNsfwHardLocked) {
                    MindfulPillBadge(
                        text = "LOCKED • ${HardBlockPolicy.formatRemaining(state.wellbeing.nsfwHardBlockUntilMs)}",
                        color = MindfulTokens.RoseRed,
                    )
                }
            }
            Switch(
                checked = state.wellbeing.blockNsfwSites,
                onCheckedChange = { if (!nsfwSwitchDisabled) onToggleBlockNsfwSites() },
                enabled = !nsfwSwitchDisabled,
            )
        }
        if (!isNsfwHardLocked) {
            OutlinedButton(
                onClick = { onLockNsfwForDays(7) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Hard-Lock NSFW Filter (7 Days)")
            }
        }
    }

    OutlinedTextField(
        value = urlInput,
        onValueChange = onUrlInputChange,
        label = { Text("Domain or URL (e.g. reddit.com)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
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
                FilterChip(
                    selected = urlInput.equals(preset, ignoreCase = true),
                    onClick = { onUrlInputChange(preset) },
                    label = { Text(preset) },
                )
            }
        }
    }

    Text("Hard Block Duration (optional)", style = MaterialTheme.typography.labelMedium)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(0, 1, 3, 7, 14, 30).forEach { days ->
            FilterChip(
                selected = hardBlockDays == days,
                onClick = { onSelectHardBlockDays(days) },
                label = { Text(if (days == 0) "Flexible" else "${days}d Hard") },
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onAddNormalWebsite,
            enabled = urlInput.isNotBlank(),
            modifier = Modifier.weight(1f),
        ) {
            Text(if (hardBlockDays > 0) "Hard Block ${hardBlockDays}d" else "Block Site")
        }
        OutlinedButton(
            onClick = onRequestAddNsfwWebsite,
            enabled = urlInput.isNotBlank(),
            modifier = Modifier.weight(1f),
        ) {
            Text("Mark NSFW")
        }
    }

    Text(
        text = "Blocked Websites (${state.wellbeing.blockedWebsites.size})",
        style = MaterialTheme.typography.titleSmall,
    )
    if (isWebsiteSettingsLocked && state.wellbeing.blockedWebsites.isNotEmpty()) {
        Text(
            text = "Removal is locked across all sites while Website Blocker Settings Hard-Lock is active.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (state.wellbeing.blockedWebsites.isEmpty()) {
        Text(
            text = "No custom blocked websites.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        MindfulSearchField(
            query = siteSearchQuery,
            onQueryChange = { siteSearchQuery = it },
            placeholder = "Filter blocked websites...",
        )
        if (filteredWebsites.isEmpty()) {
            Text(
                text = "No blocked websites match \"$siteSearchQuery\".",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        filteredWebsites.forEach { host ->
            val hostUntil = state.wellbeing.siteHardBlockUntilMs[host] ?: 0L
            val hostLocked = HardBlockPolicy.isActive(hostUntil)
            val removalBlocked = hostLocked || isWebsiteSettingsLocked
            MindfulCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(host, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        if (hostLocked) {
                            MindfulPillBadge(
                                text = HardBlockPolicy.formatRemaining(hostUntil),
                                color = MindfulTokens.RoseRed,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!hostLocked) {
                            TextButton(onClick = { onLockWebsiteForDays(host, 7) }) {
                                Text("Lock 7d")
                            }
                        }
                        if (!removalBlocked) {
                            TextButton(onClick = { onRemoveBlockedWebsite(host) }) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.wellbeing.nsfwWebsites.isNotEmpty()) {
        Text(
            text = "Custom NSFW Websites (${state.wellbeing.nsfwWebsites.size})",
            style = MaterialTheme.typography.titleSmall,
        )
        state.wellbeing.nsfwWebsites.forEach { host ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(host, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Locked",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
