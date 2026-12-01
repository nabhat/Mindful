package com.mindful.android.domain.usage

import com.mindful.android.models.AppInfoItem
import com.mindful.android.models.AppUsageMetrics

enum class UsageSortType {
    SCREEN_USAGE,
    NETWORK_USAGE,
    ALPHABETIC,
}

/**
 * Pure Kotlin aggregation, filtering, and sorting logic for Dashboard & Statistics screens.
 */
object AppUsageFilter {

    fun aggregateUsage(
        usages: Map<String, AppUsageMetrics>,
        excludedPackages: Set<String> = emptySet(),
    ): AppUsageMetrics {
        var total = AppUsageMetrics()
        for ((pkg, metric) in usages) {
            if (pkg !in excludedPackages) {
                total += metric
            }
        }
        return total
    }

    fun filterAndSort(
        apps: List<AppInfoItem>,
        usages: Map<String, AppUsageMetrics>,
        sortType: UsageSortType,
        includeUnused: Boolean,
        query: String,
        reverse: Boolean = false,
        guardedPackages: Set<String> = emptySet(),
        onlyGuarded: Boolean = false,
    ): List<AppInfoItem> {
        val trimmedQuery = query.trim().lowercase()
        var filtered = apps.distinctBy { it.packageName }.filter { app ->
            val matchesQuery = trimmedQuery.isEmpty() ||
                app.name.lowercase().contains(trimmedQuery) ||
                app.packageName.lowercase().contains(trimmedQuery)
            if (!matchesQuery) return@filter false

            if (onlyGuarded) {
                return@filter app.packageName in guardedPackages
            }

            if (includeUnused) return@filter true

            val usage = usages[app.packageName]
            when (sortType) {
                UsageSortType.SCREEN_USAGE -> (usage?.screenTimeSec ?: 0) > 0
                UsageSortType.NETWORK_USAGE -> (usage?.totalDataKb ?: 0) > 0
                UsageSortType.ALPHABETIC -> true
            }
        }

        filtered = when (sortType) {
            UsageSortType.SCREEN_USAGE ->
                filtered.sortedByDescending { usages[it.packageName]?.screenTimeSec ?: 0 }

            UsageSortType.NETWORK_USAGE ->
                filtered.sortedByDescending { usages[it.packageName]?.totalDataKb ?: 0 }

            UsageSortType.ALPHABETIC ->
                filtered.sortedBy { it.name.lowercase() }
        }

        return if (reverse) filtered.reversed() else filtered
    }
}
