package com.studia.tracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.studia.tracker.R

object Palette {
    val Lavender = Color(0xFFC3C4F7)
    val LavenderDeep = Color(0xFFA9ABF0)
    val LavenderSoft = Color(0xFFE4E4FC)
    val Indigo = Color(0xFF5E62C8)
    val IndigoSoft = Color(0xFF8F92DE)
    val Ink = Color(0xFF17171C)
    val Muted = Color(0xFF6E6E80)
    val Paper = Color(0xFFFFFFFF)
    val Mist = Color(0xFFF4F3FA)
    val Chip = Color(0xFFEDECF3)
    val Peach = Color(0xFFF5CBAA)
    val Sky = Color(0xFFCFE2F6)
    val Blush = Color(0xFFF6C7DA)
    val Mint = Color(0xFFCDEBD8)
    val Rose = Color(0xFFD9467A)
    val Glass = Color(0x59FFFFFF)
}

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
fun StudiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Palette.Indigo,
            onPrimary = Color.White,
            primaryContainer = Palette.LavenderSoft,
            onPrimaryContainer = Palette.Ink,
            secondary = Palette.Ink,
            onSecondary = Color.White,
            background = Palette.Lavender,
            onBackground = Palette.Ink,
            surface = Palette.Paper,
            onSurface = Palette.Ink,
            surfaceVariant = Palette.Chip,
            onSurfaceVariant = Palette.Muted,
            surfaceContainerLow = Palette.Paper,
            surfaceContainerHigh = Palette.Paper,
            surfaceContainerHighest = Palette.Mist,
            outline = Color(0xFFD9D8E4),
            error = Palette.Rose,
        ),
        typography = StudiaType,
        content = content,
    )
}
