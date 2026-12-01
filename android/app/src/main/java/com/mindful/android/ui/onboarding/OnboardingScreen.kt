package com.mindful.android.ui.onboarding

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindful.android.ui.PermissionCheckItem
import com.mindful.android.ui.theme.MindfulActionButton
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulChip
import com.mindful.android.ui.theme.MindfulGroupedBlock
import com.mindful.android.ui.theme.MindfulInsetDivider
import com.mindful.android.ui.theme.MindfulLinearBar
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulTokens
import com.mindful.android.ui.theme.MindfulViewingHeader

private data class OnboardingIntroPage(
    val title: String,
    val description: String,
)

private val INTRO_PAGES = listOf(
    OnboardingIntroPage(
        title = "Reclaim Your Attention",
        description = "Set daily timers, launch limits, active period windows, and X-day app Hard Blocks to curb impulsive usage.",
    ),
    OnboardingIntroPage(
        title = "Block Shorts, Sites & Bedtime",
        description = "Cap short-form feeds, lock distracting websites for days, batch noisy notifications, and schedule wind-down routines.",
    ),
    OnboardingIntroPage(
        title = "Private & Protected On-Device",
        description = "All usage history stays locally in encrypted Room storage on your device, with Invincible Mode and optional Device Admin lock.",
    ),
)

/**
 * First-launch onboarding walkthrough and essential Android permission checklist aligned with One UI.
 */
@Composable
fun OnboardingScreen(
    permissions: List<PermissionCheckItem>,
    onFinishOnboarding: () -> Unit,
) {
    val totalSteps = INTRO_PAGES.size + 1
    var stepIndex by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MindfulPillBadge(
                        text = "Step ${stepIndex + 1} of $totalSteps",
                        color = MaterialTheme.colorScheme.primary,
                    )
                    TextButton(onClick = onFinishOnboarding) {
                        Text("Skip")
                    }
                }

                MindfulLinearBar(
                    progress = (stepIndex + 1).toFloat() / totalSteps.toFloat(),
                    height = 5.dp,
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (stepIndex < INTRO_PAGES.size) {
                    val page = INTRO_PAGES[stepIndex]
                    Spacer(modifier = Modifier.height(16.dp))
                    MindfulViewingHeader(
                        title = page.title,
                        subtitle = page.description,
                    )
                } else {
                    val tick = refreshTick
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Essential Permissions",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        MindfulChip(
                            label = "Refresh",
                            selected = false,
                            onClick = { refreshTick++ },
                        )
                    }
                    Text(
                        text = "Grant core permissions for usage tracking, timers, and bedtime routines (check #$tick).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    MindfulGroupedBlock {
                        val list = permissions.take(5)
                        list.forEachIndexed { index, item ->
                            val granted = item.isGranted()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    MindfulPillBadge(
                                        text = if (granted) "Granted" else "Recommended",
                                        color = if (granted) MindfulTokens.EmeraldGreen else MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (!granted) {
                                    MindfulChip(
                                        label = "Grant",
                                        selected = true,
                                        onClick = {
                                            item.request()
                                            refreshTick++
                                        },
                                    )
                                }
                            }
                            if (index < list.lastIndex) {
                                MindfulInsetDivider()
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (stepIndex > 0) {
                    MindfulActionButton(
                        text = "Back",
                        onClick = { stepIndex-- },
                        filled = false,
                        modifier = Modifier.weight(1f),
                    )
                }
                MindfulActionButton(
                    text = if (stepIndex < totalSteps - 1) "Next" else "Finish Setup",
                    onClick = {
                        if (stepIndex < totalSteps - 1) {
                            stepIndex++
                        } else {
                            onFinishOnboarding()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
