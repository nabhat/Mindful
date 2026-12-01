package com.mindful.android.ui.settings

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.mindful.android.ui.theme.MindfulTokens

/**
 * Custom Slate/Sky palette inspired by GateFocus (study_launcher) with selectable accent presets.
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
        val darkAccent = if (accentName == "Indigo") Color(0xFF818CF8) else rawSeed
        val lightAccent = if (accentName == "Sky") Color(0xFF0284C7) else rawSeed

        return if (isDark) {
            darkColorScheme(
                primary = darkAccent,
                onPrimary = MindfulTokens.PrimaryDarkInk,
                primaryContainer = darkAccent.copy(alpha = 0.18f),
                onPrimaryContainer = darkAccent,
                secondary = MindfulTokens.EmeraldGreen,
                onSecondary = MindfulTokens.PrimaryDarkInk,
                secondaryContainer = MindfulTokens.EmeraldGreen.copy(alpha = 0.18f),
                onSecondaryContainer = MindfulTokens.EmeraldGreen,
                tertiary = MindfulTokens.AmberYellow,
                error = MindfulTokens.RoseRed,
                background = MindfulTokens.ObsidianBg,
                onBackground = MindfulTokens.TextPrimaryDark,
                surface = MindfulTokens.NavSlate,
                onSurface = MindfulTokens.TextPrimaryDark,
                surfaceVariant = MindfulTokens.CardBgDark,
                onSurfaceVariant = MindfulTokens.TextSecondaryDark,
                surfaceContainerLowest = MindfulTokens.ObsidianBg,
                surfaceContainerLow = MindfulTokens.NavSlate,
                surfaceContainer = MindfulTokens.SurfaceSlate,
                surfaceContainerHigh = MindfulTokens.CardBgDark,
                surfaceContainerHighest = MindfulTokens.CardBgDark,
                outline = MindfulTokens.CardBorderDark,
                outlineVariant = MindfulTokens.DividerDark,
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
                error = Color(0xFFDC2626),
                background = Color(0xFFF8FAFC),
                onBackground = Color(0xFF0F172A),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0F172A),
                surfaceVariant = Color(0xFFF1F5F9),
                onSurfaceVariant = Color(0xFF475569),
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = Color(0xFFF8FAFC),
                surfaceContainer = Color(0xFFF1F5F9),
                surfaceContainerHigh = Color(0xFFE2E8F0),
                surfaceContainerHighest = Color(0xFFCBD5E1),
                outline = Color(0xFFCBD5E1),
                outlineVariant = Color(0xFFE2E8F0),
            )
        }
    }
}
