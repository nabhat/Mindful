package com.mindful.android.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    val activeLimitCount = state.restrictions.values.count {
        it.timerSec > 0 || it.launchLimit > 0 || it.periodDurationInMins > 0 || !it.canAccessInternet
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mindful Dashboard",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (isSelfRestart) {
                        "Restarted cleanly • Native Android"
                    } else {
                        "Today's digital wellbeing summary"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = onRefresh, enabled = !state.isLoading) {
                Text("Refresh")
            }
        }

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlanceMetricCard(
                modifier = Modifier.weight(1f),
                title = "Screen Time",
                value = DateTimeUtils.secondsToTimeStr(state.totalUsage.screenTimeSec),
                subtitle = "${state.usagesByPackage.size} active apps",
            )
            GlanceMetricCard(
                modifier = Modifier.weight(1f),
                title = "Data Used",
                value = Utils.formatDataMBs(state.totalUsage.totalDataKb / 1024),
                subtitle = "Mobile ${Utils.formatDataMBs(state.totalUsage.mobileDataKb / 1024)} • Wi-Fi ${Utils.formatDataMBs(state.totalUsage.wifiDataKb / 1024)}",
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlanceMetricCard(
                modifier = Modifier.weight(1f),
                title = "Shorts Watched",
                value = DateTimeUtils.secondsToTimeStr((state.shortsScreenTimeMs / 1000L).toInt()),
                subtitle = "Short-form video time",
            )
            GlanceMetricCard(
                modifier = Modifier.weight(1f),
                title = "Active Limits",
                value = activeLimitCount.toString(),
                subtitle = "Timers, launches & VPN blocks",
            )
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Quick Actions", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenAppsTab,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Manage App Limits")
                    }
                    OutlinedButton(
                        onClick = onOpenPermissionsTab,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Permissions")
                    }
                }
            }
        }
    }
}

@Composable
private fun GlanceMetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
