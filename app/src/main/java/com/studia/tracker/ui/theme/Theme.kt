package com.studia.tracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.studia.tracker.R

enum class ThemeName(val label: String) { LAVENDER("Lavender"), BLUSH("Blush"), SAGE("Sage"), PEACH("Peach") }
enum class ThemeMode(val label: String) { SYSTEM("Auto"), LIGHT("Light"), DARK("Dark") }

/**
 * Colour roles. Names follow the original lavender design:
 * Lavender = screen background, Indigo = accent, Ink = text, Paper = cards,
 * Strong / OnStrong = the black pill (it turns light in dark mode).
 */
@Immutable
data class StudiaColors(
    val isDark: Boolean,
    val Lavender: Color,
    val LavenderSoft: Color,
    val Indigo: Color,
    val OnAccent: Color,
    val Ink: Color,
    val Muted: Color,
    val Paper: Color,
    val Surface: Color,
    val Mist: Color,
    val Chip: Color,
    val Glass: Color,
    val Strong: Color,
    val OnStrong: Color,
    val Outline: Color,
    val Peach: Color,
    val Sky: Color,
    val Blush: Color,
    val Mint: Color,
    val Rose: Color,
)

private data class Family(val bg: Color, val soft: Color, val accent: Color, val darkBg: Color, val darkCard: Color, val darkMist: Color, val darkSoft: Color, val darkAccent: Color)

private fun family(t: ThemeName) = when (t) {
    ThemeName.LAVENDER -> Family(Color(0xFFC3C4F7), Color(0xFFE4E4FC), Color(0xFF5E62C8), Color(0xFF15141F), Color(0xFF22202F), Color(0xFF2B2939), Color(0xFF2F2D4C), Color(0xFFA6A8F7))
    ThemeName.BLUSH -> Family(Color(0xFFF6C6D8), Color(0xFFFCE7EF), Color(0xFFC2457A), Color(0xFF1B1418), Color(0xFF2A2026), Color(0xFF33272E), Color(0xFF47283A), Color(0xFFF29BBE))
    ThemeName.SAGE -> Family(Color(0xFFC5DCC8), Color(0xFFE5F1E6), Color(0xFF3F7A57), Color(0xFF131915), Color(0xFF1F2822), Color(0xFF27322B), Color(0xFF26402F), Color(0xFF96D0A8))
    ThemeName.PEACH -> Family(Color(0xFFF8D0B4), Color(0xFFFDEBDD), Color(0xFFC0602F), Color(0xFF1B1612), Color(0xFF2A221C), Color(0xFF342A22), Color(0xFF4A3122), Color(0xFFF4AE84))
}

fun studiaColors(t: ThemeName, dark: Boolean): StudiaColors {
    val f = family(t)
    return if (!dark) StudiaColors(
        isDark = false,
        Lavender = f.bg, LavenderSoft = f.soft, Indigo = f.accent, OnAccent = Color.White,
        Ink = Color(0xFF17171C), Muted = Color(0xFF6E6E80),
        Paper = Color.White, Surface = Color.White, Mist = Color(0xFFF4F3FA), Chip = Color(0xFFEDECF3),
        Glass = Color(0x59FFFFFF), Strong = Color(0xFF17171C), OnStrong = Color.White, Outline = Color(0xFFDDDCE6),
        Peach = Color(0xFFF5CBAA), Sky = Color(0xFFCFE2F6), Blush = Color(0xFFF6C7DA), Mint = Color(0xFFCDEBD8),
        Rose = Color(0xFFD9467A),
    ) else StudiaColors(
        isDark = true,
        Lavender = f.darkBg, LavenderSoft = f.darkSoft, Indigo = f.darkAccent, OnAccent = Color(0xFF16151C),
        Ink = Color(0xFFF2EFF7), Muted = Color(0xFFA9A6B8),
        Paper = f.darkCard, Surface = f.darkBg, Mist = f.darkMist, Chip = Color(0xFF3A3748),
        Glass = Color(0x17FFFFFF), Strong = Color(0xFFF2EFF7), OnStrong = Color(0xFF16151C), Outline = Color(0xFF3A3848),
        Peach = Color(0xFF4E3A2E), Sky = Color(0xFF2A3B4F), Blush = Color(0xFF4B2B3C), Mint = Color(0xFF27402F),
        Rose = Color(0xFFF07FA5),
    )
}

/** Light-mode accent for a theme, for swatches and the widget. */
fun themeAccent(t: ThemeName) = family(t).accent
fun themeBg(t: ThemeName) = family(t).bg

val LocalStudia = staticCompositionLocalOf { studiaColors(ThemeName.LAVENDER, false) }

val Palette: StudiaColors
    @Composable @ReadOnlyComposable get() = LocalStudia.current

@OptIn(ExperimentalTextApi::class)
private fun outfit(w: Int) = Font(
    R.font.outfit,
    weight = FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
)

val Outfit = FontFamily(outfit(300), outfit(400), outfit(500), outfit(600), outfit(700))

private fun style(size: Int, weight: Int, line: Int = (size * 1.25).toInt(), spacing: Double = 0.0) = TextStyle(
    fontFamily = Outfit,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

private val StudiaType = Typography(
    displayLarge = style(44, 500, 48, -1.0),
    displayMedium = style(38, 500, 42, -0.8),
    headlineLarge = style(32, 500, 36, -0.6),
    headlineMedium = style(26, 500, 30, -0.4),
    headlineSmall = style(22, 500, 27, -0.2),
    titleLarge = style(20, 600, 24),
    titleMedium = style(17, 600, 22),
    titleSmall = style(15, 600, 20),
    bodyLarge = style(16, 400, 22),
    bodyMedium = style(14, 400, 20),
    bodySmall = style(12, 400, 16),
    labelLarge = style(14, 500, 18),
    labelMedium = style(12, 500, 16),
    labelSmall = style(11, 500, 14, 0.2),
)

@Composable
fun StudiaTheme(theme: ThemeName, dark: Boolean, content: @Composable () -> Unit) {
    val c = studiaColors(theme, dark)
    val scheme = if (dark) darkColorScheme(
        primary = c.Indigo, onPrimary = c.OnAccent, primaryContainer = c.LavenderSoft, onPrimaryContainer = c.Ink,
        secondary = c.Strong, onSecondary = c.OnStrong, background = c.Lavender, onBackground = c.Ink,
        surface = c.Paper, onSurface = c.Ink, surfaceVariant = c.Chip, onSurfaceVariant = c.Muted,
        surfaceContainerLow = c.Paper, surfaceContainer = c.Paper, surfaceContainerHigh = c.Paper, surfaceContainerHighest = c.Mist,
        outline = c.Outline, error = c.Rose,
    ) else lightColorScheme(
        primary = c.Indigo, onPrimary = c.OnAccent, primaryContainer = c.LavenderSoft, onPrimaryContainer = c.Ink,
        secondary = c.Strong, onSecondary = c.OnStrong, background = c.Lavender, onBackground = c.Ink,
        surface = c.Paper, onSurface = c.Ink, surfaceVariant = c.Chip, onSurfaceVariant = c.Muted,
        surfaceContainerLow = c.Paper, surfaceContainer = c.Paper, surfaceContainerHigh = c.Paper, surfaceContainerHighest = c.Mist,
        outline = c.Outline, error = c.Rose,
    )
    CompositionLocalProvider(LocalStudia provides c) {
        MaterialTheme(colorScheme = scheme, typography = StudiaType, content = content)
    }
}
