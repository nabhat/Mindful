package com.mindful.android.ui.settings

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.mindful.android.ui.theme.MindfulTokens

/**
 * Samsung One UI tonal palette (true dark OLED canvas with soft elevated 26dp Focus Blocks in
 * dark mode, cool One UI light-grey canvas with crisp white Focus Blocks in light mode) paired
 * with selectable accent presets.
 */
object MindfulThemePalette {
    val presets: Map<String, Long> = linkedMapOf(
        "Sky" to 0xFF38BDF8L,
        "Indigo" to 0xFF3F51B5L,
        "Emerald" to 0xFF10B981L,
        "Teal" to 0xFF009688L,
        "Amber" to 0xFFF59E0BL,
        "Orange" to 0xFFFF9800L,
        "Pink" to 0xFFE91E63L,
        "Purple" to 0xFF9C27B0L,
        "Red" to 0xFFEF4444L,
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

    fun seedColorArgb(name: String): Long = presets[name] ?: 0xFF38BDF8L

    fun colorSchemeForAccent(accentName: String, isDark: Boolean): ColorScheme {
        val rawSeed = Color(seedColorArgb(accentName))
        val darkAccent = when (accentName) {
            "Sky" -> Color(0xFF3E91FF)
            "Indigo" -> Color(0xFF7986CB)
            else -> rawSeed
        }
        val lightAccent = if (accentName == "Sky") Color(0xFF0381FE) else rawSeed

        return if (isDark) {
            darkColorScheme(
                primary = darkAccent,
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = darkAccent.copy(alpha = 0.20f),
                onPrimaryContainer = darkAccent,
                secondary = MindfulTokens.EmeraldGreen,
                onSecondary = Color(0xFF062018),
                secondaryContainer = MindfulTokens.EmeraldGreen.copy(alpha = 0.18f),
                onSecondaryContainer = MindfulTokens.EmeraldGreen,
                tertiary = MindfulTokens.AmberYellow,
                error = MindfulTokens.RoseRed,
                background = MindfulTokens.OneUiDarkBg,
                onBackground = MindfulTokens.TextPrimaryDark,
                surface = MindfulTokens.OneUiDarkBg,
                onSurface = MindfulTokens.TextPrimaryDark,
                surfaceVariant = MindfulTokens.OneUiDarkChip,
                onSurfaceVariant = MindfulTokens.TextSecondaryDark,
                surfaceContainerLowest = MindfulTokens.OneUiDarkInput,
                surfaceContainerLow = MindfulTokens.OneUiDarkBg,
                surfaceContainer = MindfulTokens.OneUiDarkBlock,
                surfaceContainerHigh = MindfulTokens.OneUiDarkChip,
                surfaceContainerHighest = MindfulTokens.OneUiDarkDivider,
                outline = MindfulTokens.OneUiDarkDivider,
                outlineVariant = MindfulTokens.OneUiDarkDivider,
            )
        } else {
            lightColorScheme(
                primary = lightAccent,
                onPrimary = Color.White,
                primaryContainer = lightAccent.copy(alpha = 0.14f),
                onPrimaryContainer = lightAccent,
                secondary = Color(0xFF059669),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFF10B981).copy(alpha = 0.14f),
                onSecondaryContainer = Color(0xFF059669),
                tertiary = Color(0xFFD97706),
                error = Color(0xFFD93025),
                background = MindfulTokens.OneUiLightBg,
                onBackground = Color(0xFF010102),
                surface = MindfulTokens.OneUiLightBg,
                onSurface = Color(0xFF010102),
                surfaceVariant = Color(0xFFE9E9EE),
                onSurfaceVariant = Color(0xFF636369),
                surfaceContainerLowest = Color(0xFFF3F3F7),
                surfaceContainerLow = MindfulTokens.OneUiLightBg,
                surfaceContainer = MindfulTokens.OneUiLightBlock,
                surfaceContainerHigh = Color(0xFFEAEAEE),
                surfaceContainerHighest = Color(0xFFDEDEE4),
                outline = Color(0xFFE0E0E6),
                outlineVariant = Color(0xFFE5E5EB),
            )
        }
    }
}
