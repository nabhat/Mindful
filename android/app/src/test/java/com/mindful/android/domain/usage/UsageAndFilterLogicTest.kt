package com.mindful.android.domain.usage

import com.mindful.android.models.AppInfoItem
import com.mindful.android.models.AppUsageMetrics
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageAndFilterLogicTest {

    @Test
    fun aggregateUsage_sumsScreenAndNetworkExcludingExcludedPackages() {
        val usages = mapOf(
            "com.instagram" to AppUsageMetrics(screenTimeSec = 1200, mobileDataKb = 500, wifiDataKb = 1500),
            "com.youtube" to AppUsageMetrics(screenTimeSec = 1800, mobileDataKb = 100, wifiDataKb = 4000),
            "com.launcher" to AppUsageMetrics(screenTimeSec = 3600, mobileDataKb = 10, wifiDataKb = 20),
        )

        val total = AppUsageFilter.aggregateUsage(
            usages = usages,
            excludedPackages = setOf("com.launcher"),
        )

        assertEquals(3000, total.screenTimeSec)
        assertEquals(600, total.mobileDataKb)
        assertEquals(5500, total.wifiDataKb)
        assertEquals(6100, total.totalDataKb)
    }

    @Test
    fun filterAndSort_filtersByQueryAndZeroUsageAndSortsByMetric() {
        val apps = listOf(
            AppInfoItem(name = "YouTube", packageName = "com.youtube", isImpSysApp = false),
            AppInfoItem(name = "Instagram", packageName = "com.instagram", isImpSysApp = false),
            AppInfoItem(name = "Calculator", packageName = "com.calc", isImpSysApp = false),
        )
        val usages = mapOf(
            "com.youtube" to AppUsageMetrics(screenTimeSec = 900, mobileDataKb = 100, wifiDataKb = 900),
            "com.instagram" to AppUsageMetrics(screenTimeSec = 1500, mobileDataKb = 200, wifiDataKb = 300),
        )

        // Screen time descending, excluding zero-usage apps
        val byScreen = AppUsageFilter.filterAndSort(
            apps = apps,
            usages = usages,
            sortType = UsageSortType.SCREEN_USAGE,
            includeUnused = false,
            query = "",
        )
        assertEquals(listOf("com.instagram", "com.youtube"), byScreen.map { it.packageName })

        // Network usage descending
        val byNetwork = AppUsageFilter.filterAndSort(
            apps = apps,
            usages = usages,
            sortType = UsageSortType.NETWORK_USAGE,
            includeUnused = false,
            query = "",
        )
        assertEquals(listOf("com.youtube", "com.instagram"), byNetwork.map { it.packageName })

        // Alphabetic including unused
        val alphaAll = AppUsageFilter.filterAndSort(
            apps = apps,
            usages = usages,
            sortType = UsageSortType.ALPHABETIC,
            includeUnused = true,
            query = "",
        )
        assertEquals(listOf("com.calc", "com.instagram", "com.youtube"), alphaAll.map { it.packageName })

        // Search query filters case-insensitively
        val searched = AppUsageFilter.filterAndSort(
            apps = apps,
            usages = usages,
            sortType = UsageSortType.ALPHABETIC,
            includeUnused = true,
            query = "gram",
        )
        assertEquals(listOf("com.instagram"), searched.map { it.packageName })

        // Guarded-only filter includes zero-usage guarded apps even when includeUnused is false
        val guardedOnly = AppUsageFilter.filterAndSort(
            apps = apps,
            usages = usages,
            sortType = UsageSortType.SCREEN_USAGE,
            includeUnused = false,
            query = "",
            guardedPackages = setOf("com.calc", "com.youtube"),
            onlyGuarded = true,
        )
        assertEquals(listOf("com.youtube", "com.calc"), guardedOnly.map { it.packageName })
    }
}
