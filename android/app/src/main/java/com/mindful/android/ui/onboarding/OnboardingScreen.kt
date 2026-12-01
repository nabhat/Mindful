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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.mindful.android.ui.theme.MindfulCard
import com.mindful.android.ui.theme.MindfulPillBadge
import com.mindful.android.ui.theme.MindfulTokens

private data class OnboardingIntroPage(
    val title: String,
    val description: String,
)

private val INTRO_PAGES = listOf(
    OnboardingIntroPage(
        title = "Reclaim Your Attention",
        description = "Set daily timers, launch limits, active period windows, and restriction groups to curb impulsive app usage.",
    ),
    OnboardingIntroPage(
        title = "Block Shorts, Distractions & Bedtime",
        description = "Cap short-form feeds, filter distracting websites, batch noisy notifications, and schedule wind-down routines.",
    ),
    OnboardingIntroPage(
        title = "Private & Protected On-Device",
        description = "All usage history stays locally in encrypted Room storage on your device, with Invincible Mode and Biometric lock options.",
    ),
)

/**
 * First-launch onboarding walkthrough and essential Android permission checklist.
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

                LinearProgressIndicator(
                    progress = { (stepIndex + 1).toFloat() / totalSteps.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (stepIndex < INTRO_PAGES.size) {
                    val page = INTRO_PAGES[stepIndex]
                    Spacer(modifier = Modifier.height(12.dp))
                    MindfulCard {
                        Text(
                            text = page.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = page.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    // Reads refreshTick so permission statuses re-evaluate after Grant/Refresh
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
                        OutlinedButton(
                            onClick = { refreshTick++ },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Refresh")
                        }
                    }
                    Text(
                        text = "Grant the permissions needed for usage tracking, timers, and bedtime routines (pass #$tick).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    permissions.take(5).forEach { item ->
                        val granted = item.isGranted()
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
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    MindfulPillBadge(
                                        text = if (granted) "GRANTED" else "RECOMMENDED",
                                        color = if (granted) MindfulTokens.EmeraldGreen else MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (!granted) {
                                    Button(
                                        onClick = {
                                            item.request()
                                            refreshTick++
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text("Grant")
                                    }
                                }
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
                    OutlinedButton(
                        onClick = { stepIndex-- },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (stepIndex < totalSteps - 1) {
                            stepIndex++
                        } else {
                            onFinishOnboarding()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (stepIndex < totalSteps - 1) "Next" else "Finish Setup",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
