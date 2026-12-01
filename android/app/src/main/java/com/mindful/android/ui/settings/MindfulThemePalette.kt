package com.mindful.android.ui.settings

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Pure Kotlin seed palette matching Mindful's customizable Material accent colors.
 */
object MindfulThemePalette {
    val presets: Map<String, Long> = linkedMapOf(
        "Indigo" to 0xFF3F51B5L,
        "Blue" to 0xFF2196F3L,
        "Teal" to 0xFF009688L,
        "Green" to 0xFF4CAF50L,
        "Orange" to 0xFFFF9800L,
        "Pink" to 0xFFE91E63L,
        "Purple" to 0xFF9C27B0L,
        "Red" to 0xFFF44336L,
    )

    val supportedLocales: List<Pair<String, String>> = listOf(
        "en" to "English",
        "es" to "Español",
        "fr" to "Français",
        "de" to "Deutsch",
        "hi" to "हिन्दी",
        "ja" to "日本語",
        "pt" to "Português",
        "zh" to "中文",
    )

    fun seedColorArgb(name: String): Long = presets[name] ?: 0xFF3F51B5L

    fun colorSchemeForAccent(accentName: String, isDark: Boolean): ColorScheme {
        val seed = Color(seedColorArgb(accentName))
        return if (isDark) {
            darkColorScheme(
                primary = seed,
                secondary = seed.copy(alpha = 0.85f),
                tertiary = seed.copy(alpha = 0.7f),
            )
        } else {
            lightColorScheme(
                primary = seed,
                secondary = seed.copy(alpha = 0.85f),
                tertiary = seed.copy(alpha = 0.7f),
            )
        }
    }
}
