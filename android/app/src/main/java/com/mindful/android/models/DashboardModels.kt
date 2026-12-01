package com.mindful.android.models

/**
 * UI-friendly descriptor of an installed Android application.
 */
data class AppInfoItem(
    val name: String,
    val packageName: String,
    val isImpSysApp: Boolean = false,
    val iconBytes: ByteArray? = null,
) {
    override fun equals(other: Any?): Boolean =
        other is AppInfoItem && packageName == other.packageName

    override fun hashCode(): Int = packageName.hashCode()
}

/**
 * Aggregated or per-app daily usage metrics (screen time in seconds, data in KB).
 */
data class AppUsageMetrics(
    val screenTimeSec: Int = 0,
    val mobileDataKb: Int = 0,
    val wifiDataKb: Int = 0,
) {
    val totalDataKb: Int
        get() = mobileDataKb + wifiDataKb

    operator fun plus(other: AppUsageMetrics): AppUsageMetrics = AppUsageMetrics(
        screenTimeSec = screenTimeSec + other.screenTimeSec,
        mobileDataKb = mobileDataKb + other.mobileDataKb,
        wifiDataKb = wifiDataKb + other.wifiDataKb,
    )
}
