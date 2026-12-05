package com.lawfirm.manager.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.lawfirm.manager.R

val Navy = Color(0xFF1A237E)
val Gold = Color(0xFFC5A059)
val Paper = Color(0xFFF8F9FA)

private val Light = lightColorScheme(
    primary = Navy, onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE1FF), onPrimaryContainer = Color(0xFF000A5E),
    secondary = Gold, onSecondary = Color(0xFF2B1D00),
    secondaryContainer = Color(0xFFF6E7C8), onSecondaryContainer = Color(0xFF3A2A00),
    background = Paper, onBackground = Color(0xFF1B1B1F),
    surface = Color.White, onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFE6E7F0), onSurfaceVariant = Color(0xFF45464F),
    outline = Color(0xFF767680), error = Color(0xFFBA1A1A)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFB8C3FF), onPrimary = Color(0xFF0B1561),
    primaryContainer = Navy, onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Gold, onSecondary = Color(0xFF2B1D00),
    secondaryContainer = Color(0xFF4A3A14), onSecondaryContainer = Color(0xFFF6E7C8),
    background = Color(0xFF0E1020), onBackground = Color(0xFFE4E1E6),
    surface = Color(0xFF171A33), onSurface = Color(0xFFE4E1E6),
    surfaceVariant = Color(0xFF2A2D45), onSurfaceVariant = Color(0xFFC6C5D0),
    outline = Color(0xFF90909A), error = Color(0xFFFFB4AB)
)

val Body = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold)
)

@OptIn(ExperimentalTextApi::class)
val Heading = FontFamily(
    Font(R.font.cairo, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.cairo, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.cairo, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

/** IBM Plex Sans Arabic – used for numbers and money. */
val Numeric = FontFamily(
    Font(R.font.ibm_plex_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_semibold, FontWeight.SemiBold)
)

private fun TextStyle.h() = copy(fontFamily = Heading, fontWeight = FontWeight.Bold)
private fun TextStyle.b() = copy(fontFamily = Body)

private val T = Typography()
val AppTypography = Typography(
    displayLarge = T.displayLarge.h(), displayMedium = T.displayMedium.h(), displaySmall = T.displaySmall.h(),
    headlineLarge = T.headlineLarge.h(), headlineMedium = T.headlineMedium.h(), headlineSmall = T.headlineSmall.h(),
    titleLarge = T.titleLarge.h(), titleMedium = T.titleMedium.h(), titleSmall = T.titleSmall.h(),
    bodyLarge = T.bodyLarge.b(), bodyMedium = T.bodyMedium.b(), bodySmall = T.bodySmall.b(),
    labelLarge = T.labelLarge.b(), labelMedium = T.labelMedium.b(), labelSmall = T.labelSmall.b()
)

@Composable
fun LawFirmTheme(mode: Int, content: @Composable () -> Unit) {
    val dark = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, content = content)
}
