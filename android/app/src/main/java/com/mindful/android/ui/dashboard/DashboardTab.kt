package com.mindful.android.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.WellbeingEntity
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting
import com.mindful.android.ui.theme.MindfulActionButton
import com.mindful.android.ui.theme.MindfulAppIcon
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulLinearBar
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulRingGauge
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.utils.DateTimeUtils
import com.mindful.android.utils.Utils

private const val DAILY_SCREEN_BUDGET_SEC = 4 * 60 * 60f

@Composable
fun DashboardTab(
    state: DashboardUiState,
    wellbeing: WellbeingEntity = WellbeingEntity(),
    parentalControls: ParentalControlsEntity = ParentalControlsEntity(),
    isSelfRestart: Boolean,
    onRefresh: () -> Unit,
    onOpenAppsTab: () -> Unit,
    onOpenFocusTab: () -> Unit = {},
    onOpenAppDetails: (String) -> Unit = {},
    onOpenWellbeingTab: () -> Unit = {},
    onOpenParentalTab: () -> Unit = {},
    onOpenPermissionsTab: () -> Unit,
) {
    val guardsSummary = HardBlockPolicy.summarizeActiveGuards(
        controls = parentalControls,
        wellbeing = wellbeing,
        restrictions = state.restrictions.values,
    )
    val hardBlockedRestrictions = state.restrictions.values
        .filter { HardBlockPolicy.isActive(it.hardBlockUntilMs) }
        .sortedBy { it.hardBlockUntilMs }
    val lockedWebsites = wellbeing.siteHardBlockUntilMs.entries
        .filter { (host, until) -> host in wellbeing.blockedWebsites && HardBlockPolicy.isActive(until) }
        .sortedBy { it.value }
    val lockedSettings = HardLockedSetting.entries
        .filter { HardBlockPolicy.isSettingLocked(parentalControls, it) }
    val appsByPackage = remember(state.allApps) {
        state.allApps.associateBy { it.packageName }
    }
    val topUsedApps = remember(state.allApps, state.usagesByPackage) {
        state.usagesByPackage.entries
            .filter { it.value.screenTimeSec > 0 }
            .sortedByDescending { it.value.screenTimeSec }
            .take(4)
            .map { (pkg, metric) ->
                val app = appsByPackage[pkg]
                Triple(pkg, app, metric)
            }
    }
    val maxAppScreenSec = (topUsedApps.firstOrNull()?.third?.screenTimeSec ?: 1).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // --- Samsung One UI Top Viewing Area (Glanceable Telemetry) ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MindfulPillBadge(
                text = when {
                    isSelfRestart -> "System Recovered"
                    state.isLoading -> "Syncing Telemetry"
                    else -> "Today's Screen Balance"
                },
                color = if (state.isLoading) MindfulTokens.AmberYellow else MaterialTheme.colorScheme.primary,
            )

            MindfulRingGauge(
                progress = (state.totalUsage.screenTimeSec / DAILY_SCREEN_BUDGET_SEC).coerceIn(0.04f, 1f),
                size = 186.dp,
                strokeWidth = 12.dp,
                accent = if (state.totalUsage.screenTimeSec > DAILY_SCREEN_BUDGET_SEC) {
                    MindfulTokens.AmberYellow
                } else {
                    MaterialTheme.colorScheme.primary
                },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = DateTimeUtils.secondsToTimeStr(state.totalUsage.screenTimeSec),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Text(
                        text = "${state.usagesByPackage.size} active apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (state.isLoading) {
                MindfulLinearBar(
                    progress = 0.5f,
                    color = MaterialTheme.colorScheme.primary,
                    height = 4.dp,
                    modifier = Modifier.padding(horizontal = 48.dp),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroMiniStat(
                    modifier = Modifier.weight(1f),
                    label = "Data",
                    value = Utils.formatDataMBs(state.totalUsage.totalDataKb / 1024),
                    icon = Icons.Rounded.DataUsage,
                    accent = MaterialTheme.colorScheme.primary,
                )
                HeroMiniStat(
                    modifier = Modifier.weight(1f),
                    label = "Shorts",
                    value = DateTimeUtils.secondsToTimeStr((state.shortsScreenTimeMs / 1000L).toInt()),
                    icon = Icons.Rounded.PlayCircleOutline,
                    accent = MindfulTokens.AmberYellow,
                )
                HeroMiniStat(
                    modifier = Modifier.weight(1f),
                    label = "Guards",
                    value = guardsSummary.totalGuards.toString(),
                    icon = Icons.Rounded.Shield,
                    accent = if (guardsSummary.totalHardLocks > 0) MindfulTokens.RoseRed else MindfulTokens.EmeraldGreen,
                )
            }
        }

        // --- Samsung One UI Lower Interaction Area (26dp Focus Blocks) ---
        if (guardsSummary.totalHardLocks > 0) {
            MindfulSectionHeader(
                title = "Active Hard Locks",
                badge = "${guardsSummary.totalHardLocks} Locked",
                badgeColor = MindfulTokens.RoseRed,
            )
            MindfulCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                borderColor = MindfulTokens.RoseRed.copy(alpha = 0.4f),
            ) {
                hardBlockedRestrictions.forEach { restriction ->
                    val app = appsByPackage[restriction.appPackage]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAppDetails(restriction.appPackage) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MindfulAppIcon(
                            iconBytes = app?.iconBytes,
                            contentDescription = app?.name ?: restriction.appPackage,
                            size = 30.dp,
                        )
                        Text(
                            text = app?.name ?: restriction.appPackage,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        MindfulPillBadge(
                            text = HardBlockPolicy.formatRemaining(restriction.hardBlockUntilMs),
                            color = MindfulTokens.RoseRed,
                        )
                    }
                }

                lockedWebsites.forEach { (host, untilMs) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenWellbeingTab)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Site • $host",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        MindfulPillBadge(
                            text = HardBlockPolicy.formatRemaining(untilMs),
                            color = MindfulTokens.RoseRed,
                        )
                    }
                }

                if (guardsSummary.nsfwHardLocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenWellbeingTab)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Adult / NSFW Filter",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        MindfulPillBadge(
                            text = HardBlockPolicy.formatRemaining(wellbeing.nsfwHardBlockUntilMs),
                            color = MindfulTokens.RoseRed,
                        )
                    }
                }

                lockedSettings.forEach { setting ->
                    val untilMs = parentalControls.hardLockedSettings[setting.key] ?: 0L
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenParentalTab)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = setting.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        MindfulPillBadge(
                            text = HardBlockPolicy.formatRemaining(untilMs),
                            color = MindfulTokens.RoseRed,
                        )
                    }
                }
            }
        }

        if (topUsedApps.isNotEmpty()) {
            MindfulSectionHeader(title = "Top Apps Today")
            MindfulGroupedBlock {
                topUsedApps.forEachIndexed { index, (pkg, app, metric) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAppDetails(pkg) }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MindfulAppIcon(
                            iconBytes = app?.iconBytes,
                            contentDescription = app?.name ?: pkg,
                            size = 38.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = app?.name ?: pkg,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = DateTimeUtils.secondsToTimeStr(metric.screenTimeSec),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            MindfulLinearBar(
                                progress = metric.screenTimeSec.toFloat() / maxAppScreenSec.toFloat(),
                                color = if (state.restrictions[pkg]?.let { HardBlockPolicy.isAppGuarded(it) } == true) {
                                    MindfulTokens.EmeraldGreen
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                height = 5.dp,
                            )
                        }
                    }
                    if (index < topUsedApps.lastIndex) {
                        MindfulInsetDivider()
                    }
                }
                MindfulInsetDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAppsTab)
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "View All Apps & Limits",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        MindfulSectionHeader(title = "Quick Actions")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MindfulCard(
                modifier = Modifier.weight(1f),
                onClick = onOpenFocusTab,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Focus Studio",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Start timed lock",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MindfulCard(
                modifier = Modifier.weight(1f),
                onClick = onOpenPermissionsTab,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MindfulTokens.EmeraldGreen,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Guardians",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${guardsSummary.guardedAppsCount} apps guarded",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (topUsedApps.isEmpty()) {
            MindfulActionButton(
                text = if (state.isLoading) "Syncing Telemetry..." else "Browse Apps & Hard Blocks",
                onClick = onOpenAppsTab,
                icon = Icons.Rounded.Apps,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!state.isLoading) {
                MindfulActionButton(
                    text = "Refresh Telemetry",
                    onClick = onRefresh,
                    filled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    MindfulCard(
        modifier = modifier,
        contentPadding = 14.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum",
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
