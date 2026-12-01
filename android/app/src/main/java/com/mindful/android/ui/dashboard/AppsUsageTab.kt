package com.mindful.android.ui.dashboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.usage.UsageSortType
import com.mindful.android.enums.ReminderType
import com.mindful.android.models.AppInfoItem
import com.mindful.android.models.AppUsageMetrics
import com.mindful.android.ui.theme.MindfulAppIcon
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulLinearBar
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSearchField
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.utils.DateTimeUtils
import com.mindful.android.utils.Utils

@Composable
fun AppsUsageTab(
    state: DashboardUiState,
    parentalControls: ParentalControlsEntity = ParentalControlsEntity(),
    restrictionGroups: List<RestrictionGroupEntity> = emptyList(),
    isAdminGranted: Boolean = true,
    onRequestAdmin: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onSortTypeChange: (UsageSortType) -> Unit,
    onToggleIncludeUnused: () -> Unit,
    onToggleOnlyGuarded: () -> Unit = {},
    onSelectApp: (String?) -> Unit = {},
    onHardBlockAppDays: (appPackage: String, days: Int) -> Unit = { _, _ -> },
    onSaveAppLimits: (
        appPackage: String,
        timerSec: Int,
        launchLimit: Int,
        reminderType: ReminderType,
        canAccessInternet: Boolean,
        activePeriodStart: Int,
        activePeriodEnd: Int,
    ) -> Unit,
) {
    val selectedPackage = state.selectedAppPackage
    if (selectedPackage != null) {
        val targetApp = state.allApps.firstOrNull { it.packageName == selectedPackage }
            ?: AppInfoItem(name = selectedPackage, packageName = selectedPackage, isImpSysApp = false)
        val existing = state.restrictions[selectedPackage]
            ?: AppRestrictionEntity(appPackage = selectedPackage)
        AppDetailsScreen(
            app = targetApp,
            todayUsage = state.usagesByPackage[selectedPackage] ?: AppUsageMetrics(),
            launchesToday = state.launchCounts[selectedPackage] ?: 0,
            history = state.selectedAppHistory,
            restriction = existing,
            restrictionGroups = restrictionGroups,
            parentalControls = parentalControls,
            isAdminGranted = isAdminGranted,
            onRequestAdmin = onRequestAdmin,
            onBack = { onSelectApp(null) },
            onHardBlockDays = { days -> onHardBlockAppDays(selectedPackage, days) },
            onSaveLimits = { timerSec, launchLimit, reminderType, canAccessInternet, activePeriodStart, activePeriodEnd ->
                onSaveAppLimits(
                    selectedPackage,
                    timerSec,
                    launchLimit,
                    reminderType,
                    canAccessInternet,
                    activePeriodStart,
                    activePeriodEnd,
                )
            },
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MindfulSearchField(
            query = state.searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Search installed apps...",
        )

        val guardedCount = HardBlockPolicy.countGuardedApps(state.restrictions.values)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MindfulChip(
                label = "Guarded ($guardedCount)",
                selected = state.onlyGuarded,
                onClick = onToggleOnlyGuarded,
            )
            MindfulChip(
                label = "Screen Time",
                selected = state.sortType == UsageSortType.SCREEN_USAGE,
                onClick = { onSortTypeChange(UsageSortType.SCREEN_USAGE) },
            )
            MindfulChip(
                label = "Network",
                selected = state.sortType == UsageSortType.NETWORK_USAGE,
                onClick = { onSortTypeChange(UsageSortType.NETWORK_USAGE) },
            )
            MindfulChip(
                label = "A-Z",
                selected = state.sortType == UsageSortType.ALPHABETIC,
                onClick = { onSortTypeChange(UsageSortType.ALPHABETIC) },
            )
            MindfulChip(
                label = "Include unused",
                selected = state.includeUnused,
                onClick = onToggleIncludeUnused,
            )
        }

        if (state.filteredApps.isEmpty() && !state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No matching apps found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val maxUsageSec = state.filteredApps.maxOfOrNull {
                state.usagesByPackage[it.packageName]?.screenTimeSec ?: 0
            }?.coerceAtLeast(1) ?: 1

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.filteredApps, key = { it.packageName }) { app ->
                    val usage = state.usagesByPackage[app.packageName] ?: AppUsageMetrics()
                    val restriction = state.restrictions[app.packageName]
                    val launches = state.launchCounts[app.packageName] ?: 0
                    AppUsageRow(
                        app = app,
                        usage = usage,
                        maxUsageSec = maxUsageSec,
                        launches = launches,
                        restriction = restriction,
                        onClick = { onSelectApp(app.packageName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppUsageRow(
    app: AppInfoItem,
    usage: AppUsageMetrics,
    maxUsageSec: Int,
    launches: Int,
    restriction: AppRestrictionEntity?,
    onClick: () -> Unit,
) {
    MindfulCard(
        onClick = onClick,
        contentPadding = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MindfulAppIcon(
                iconBytes = app.iconBytes,
                contentDescription = app.name,
                size = 42.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(DateTimeUtils.secondsToTimeStr(usage.screenTimeSec))
                        append(" • ")
                        append(Utils.formatDataMBs(usage.totalDataKb / 1024))
                        if (launches > 0) append(" • $launches launches")
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (usage.screenTimeSec > 0) {
                    MindfulLinearBar(
                        progress = usage.screenTimeSec.toFloat() / maxUsageSec.toFloat(),
                        color = if (restriction != null && HardBlockPolicy.isActive(restriction.hardBlockUntilMs)) {
                            MindfulTokens.RoseRed
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        height = 4.dp,
                    )
                }
                val isHardBlocked = restriction != null && HardBlockPolicy.isActive(restriction.hardBlockUntilMs)
                if (restriction != null && HardBlockPolicy.isAppGuarded(restriction)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        if (isHardBlocked) {
                            MindfulPillBadge(
                                text = "HARD BLOCK • ${HardBlockPolicy.formatRemaining(restriction.hardBlockUntilMs)}",
                                color = MindfulTokens.RoseRed,
                            )
                        }
                        if (restriction.timerSec > 0) {
                            MindfulPillBadge(
                                text = "TIMER ${DateTimeUtils.minutesToTimeStr(restriction.timerSec / 60)}",
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (restriction.launchLimit > 0) {
                            MindfulPillBadge(
                                text = "MAX ${restriction.launchLimit}",
                                color = MindfulTokens.AmberYellow,
                            )
                        }
                        if (restriction.periodDurationInMins > 0) {
                            MindfulPillBadge(
                                text = "WINDOW",
                                color = MindfulTokens.EmeraldGreen,
                            )
                        }
                        if (!restriction.canAccessInternet) {
                            MindfulPillBadge(
                                text = "NET OFF",
                                color = MindfulTokens.RoseRed,
                            )
                        }
                    }
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open details",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
