package com.languesy.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.languesy.app.data.AppThemeMode

@Immutable
data class LanguesyColors(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentBrass: Color,
    val accentTeal: Color,
    val ratingAgain: Color,
    val ratingHard: Color,
    val ratingGood: Color,
    val ratingEasy: Color,
    val isSmokedGlass: Boolean
)

val SmokedGlassPalette = LanguesyColors(
    backgroundTop = Color(0xFF14181F),
    backgroundBottom = Color(0xFF0E1116),
    glassSurface = Color(0xB81D232D),
    glassSurfaceElevated = Color(0xCC252D3A),
    glassBorder = Color(0x2EF2EFE9),
    textPrimary = Color(0xFFF2EFE9),
    textSecondary = Color(0xFFC2C8D1),
    textMuted = Color(0xFF8C96A6),
    accentBrass = Color(0xFFD4A857),
    accentTeal = Color(0xFF5BA8A0),
    ratingAgain = Color(0xFFE06C65),
    ratingHard = Color(0xFFD99A52),
    ratingGood = Color(0xFF5BA8A0),
    ratingEasy = Color(0xFF7CB88E),
    isSmokedGlass = true
)

val ClassicWarmPalette = LanguesyColors(
    backgroundTop = Color(0xFF1E1A17),
    backgroundBottom = Color(0xFF151210),
    glassSurface = Color(0xFF28221E),
    glassSurfaceElevated = Color(0xFF332B25),
    glassBorder = Color(0x33E8DCC8),
    textPrimary = Color(0xFFF5EFE6),
    textSecondary = Color(0xFFCCC0B2),
    textMuted = Color(0xFF998C7D),
    accentBrass = Color(0xFFE0A956),
    accentTeal = Color(0xFF66B2A8),
    ratingAgain = Color(0xFFE06C65),
    ratingHard = Color(0xFFE0A458),
    ratingGood = Color(0xFF66B2A8),
    ratingEasy = Color(0xFF80C08B),
    isSmokedGlass = false
)

val LocalLanguesyColors = staticCompositionLocalOf { SmokedGlassPalette }

private val LanguesyTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun LanguesyTheme(
    mode: AppThemeMode = AppThemeMode.SMOKED_GLASS,
    content: @Composable () -> Unit
) {
    val palette = if (mode == AppThemeMode.SMOKED_GLASS) SmokedGlassPalette else ClassicWarmPalette
    val colorScheme = darkColorScheme(
        primary = palette.accentBrass,
        secondary = palette.accentTeal,
        background = palette.backgroundBottom,
        surface = palette.glassSurface,
        onPrimary = Color(0xFF14181F),
        onSecondary = Color(0xFF14181F),
        onBackground = palette.textPrimary,
        onSurface = palette.textPrimary
    )

    CompositionLocalProvider(LocalLanguesyColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LanguesyTypography,
            content = content
        )
    }
}
