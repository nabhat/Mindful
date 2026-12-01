package com.mindful.android.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.ui.theme.MindfulAppIcon
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulSectionHeader
import com.mindful.android.ui.theme.MindfulStatTile
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.utils.DateTimeUtils
import com.mindful.android.utils.Utils

@Composable
fun DashboardTab(
    state: DashboardUiState,
    isSelfRestart: Boolean,
    onRefresh: () -> Unit,
    onOpenAppsTab: () -> Unit,
    onOpenPermissionsTab: () -> Unit,
) {
    val activeLimitCount = HardBlockPolicy.countGuardedApps(state.restrictions.values)
    val hardBlockedRestrictions = state.restrictions.values
        .filter { HardBlockPolicy.isActive(it.hardBlockUntilMs) }
        .sortedBy { it.hardBlockUntilMs }
    val appsByPackage = state.allApps.associateBy { it.packageName }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MindfulSectionHeader(
            title = if (isSelfRestart) "System Recovered" else "Today's Telemetry",
            badge = if (state.isLoading) "SYNCING" else "LIVE",
            badgeColor = if (state.isLoading) MindfulTokens.AmberYellow else MindfulTokens.EmeraldGreen,
        )

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MindfulStatTile(
                modifier = Modifier.weight(1f),
                label = "Screen Time",
                value = DateTimeUtils.secondsToTimeStr(state.totalUsage.screenTimeSec),
                subtitle = "${state.usagesByPackage.size} active apps",
                accent = MaterialTheme.colorScheme.primary,
                icon = Icons.Rounded.Schedule,
            )
            MindfulStatTile(
                modifier = Modifier.weight(1f),
                label = "Data Used",
                value = Utils.formatDataMBs(state.totalUsage.totalDataKb / 1024),
                subtitle = "M ${Utils.formatDataMBs(state.totalUsage.mobileDataKb / 1024)} • W ${Utils.formatDataMBs(state.totalUsage.wifiDataKb / 1024)}",
                accent = MaterialTheme.colorScheme.onSurface,
                icon = Icons.Rounded.DataUsage,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MindfulStatTile(
                modifier = Modifier.weight(1f),
                label = "Shorts Watched",
                value = DateTimeUtils.secondsToTimeStr((state.shortsScreenTimeMs / 1000L).toInt()),
                subtitle = "Short-form video feed",
                accent = MindfulTokens.AmberYellow,
                icon = Icons.Rounded.PlayCircleOutline,
            )
            MindfulStatTile(
                modifier = Modifier.weight(1f),
                label = "Active Guards",
                value = activeLimitCount.toString(),
                subtitle = if (hardBlockedRestrictions.isNotEmpty()) {
                    "${hardBlockedRestrictions.size} hard block • Timers & VPN"
                } else {
                    "Hard blocks, timers & VPN"
                },
                accent = MindfulTokens.EmeraldGreen,
                icon = Icons.Rounded.Shield,
            )
        }

        if (hardBlockedRestrictions.isNotEmpty()) {
            MindfulCard(onClick = onOpenAppsTab) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Active App Hard Blocks",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    MindfulPillBadge(
                        text = "${hardBlockedRestrictions.size} LOCKED",
                        color = MindfulTokens.RoseRed,
                    )
                }
                hardBlockedRestrictions.forEach { restriction ->
                    val app = appsByPackage[restriction.appPackage]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MindfulAppIcon(
                            iconBytes = app?.iconBytes,
                            contentDescription = app?.name ?: restriction.appPackage,
                            size = 28.dp,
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
            }
        }

        MindfulCard {
            Text(
                text = "Command Center",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Configure app timers, strict launch caps, or verify background guardian services.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenAppsTab,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("App Limits", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenPermissionsTab,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Guardians")
                }
            }
            OutlinedButton(
                onClick = onRefresh,
                enabled = !state.isLoading,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.isLoading) "Refreshing..." else "Refresh Usage Telemetry")
            }
        }
    }
}
