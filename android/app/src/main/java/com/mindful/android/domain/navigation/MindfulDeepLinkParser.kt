package com.mindful.android.domain.navigation

import java.net.URI
import java.net.URLDecoder

sealed interface DeepLinkDestination {
    data object Home : DeepLinkDestination
    data object Apps : DeepLinkDestination
    data object Focus : DeepLinkDestination
    data object Blocking : DeepLinkDestination
    data object Bedtime : DeepLinkDestination
    data object Notifications : DeepLinkDestination
    data object RestrictionGroups : DeepLinkDestination
    data object ParentalControls : DeepLinkDestination
    data object Settings : DeepLinkDestination
    data class AppDetails(val packageName: String) : DeepLinkDestination
}

/**
 * Pure Kotlin parser for `com.mindful.android://open/...` deep links from app shortcuts,
 * foreground notifications, and external automation tools.
 */
object MindfulDeepLinkParser {
    private const val EXPECTED_SCHEME = "com.mindful.android"
    private const val EXPECTED_HOST = "open"

    fun parse(uriString: String?): DeepLinkDestination? {
        if (uriString.isNullOrBlank()) return null
        val uri = runCatching { URI(uriString) }.getOrNull() ?: return null
        if (uri.scheme != EXPECTED_SCHEME || uri.host != EXPECTED_HOST) return null

        val params = parseQueryParams(uri.rawQuery)
        return when (uri.path) {
            "/home" -> when (params["tab"]?.toIntOrNull()) {
                1 -> DeepLinkDestination.Apps
                2 -> DeepLinkDestination.Notifications
                3 -> DeepLinkDestination.Bedtime
                else -> DeepLinkDestination.Home
            }

            "/focus", "/activeSession" -> DeepLinkDestination.Focus
            "/notifications" -> DeepLinkDestination.Notifications
            "/parentalControls" -> DeepLinkDestination.ParentalControls
            "/restrictionGroups" -> DeepLinkDestination.RestrictionGroups
            "/shortsBlocking", "/websitesBlocking" -> DeepLinkDestination.Blocking
            "/settings" -> DeepLinkDestination.Settings
            "/appDashboard" -> params["package"]?.takeIf { it.isNotBlank() }?.let {
                DeepLinkDestination.AppDetails(it)
            }

            else -> null
        }
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val result = HashMap<String, String>()
        for (pair in rawQuery.split("&")) {
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                val value = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                result[key] = value
            }
        }
        return result
    }
}
