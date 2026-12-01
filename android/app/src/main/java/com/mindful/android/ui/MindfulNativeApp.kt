package com.mindful.android.ui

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mindful.android.MindfulCoreController

data class PermissionCheckItem(
    val title: String,
    val isGranted: () -> Boolean,
    val request: () -> Unit,
)

@Composable
fun MindfulNativeApp(
    controller: MindfulCoreController,
    isSelfRestart: Boolean,
) {
    var refreshTick by remember { mutableStateOf(0) }

    val permissions = remember(refreshTick) {
        listOf(
            PermissionCheckItem(
                title = "Usage Access",
                isGranted = { controller.getAndAskUsageAccessPermission(false) },
                request = { controller.getAndAskUsageAccessPermission(true) },
            ),
            PermissionCheckItem(
                title = "Accessibility Service",
                isGranted = { controller.getAndAskAccessibilityPermission(false) },
                request = { controller.getAndAskAccessibilityPermission(true) },
            ),
            PermissionCheckItem(
                title = "Display Over Other Apps",
                isGranted = { controller.getAndAskDisplayOverlayPermission(false) },
                request = { controller.getAndAskDisplayOverlayPermission(true) },
            ),
            PermissionCheckItem(
                title = "Notification Listener",
                isGranted = { controller.getAndAskNotificationAccessPermission(false) },
                request = { controller.getAndAskNotificationAccessPermission(true) },
            ),
            PermissionCheckItem(
                title = "VPN (Internet Blocker)",
                isGranted = { controller.getAndAskVpnPermission(false) },
                request = { controller.getAndAskVpnPermission(true) },
            ),
        )
    }

    MaterialTheme {
        Scaffold { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Mindful Native (Kotlin + Jetpack Compose)",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = if (isSelfRestart) {
                        "Restarted cleanly. Core Android engine active."
                    } else {
                        "Core Android services connected without Flutter."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )

                Button(onClick = { refreshTick++ }) {
                    Text("Refresh Permission Status")
                }

                Spacer(modifier = Modifier.height(4.dp))

                permissions.forEach { item ->
                    val granted = item.isGranted()
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (granted) "Granted" else "Not granted",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (!granted) {
                                Button(onClick = {
                                    item.request()
                                    refreshTick++
                                }) {
                                    Text("Grant")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
