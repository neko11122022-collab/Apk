package com.riseup.smartalarm.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val background: Color,
    val cardFill: Color,
    val cardBorder: Color,
    val secondaryText: Color,
    val accent: Color,
    val accentSoft: Color,
    val divider: Color
)

val LocalGlassTokens = staticCompositionLocalOf {
    GlassTokens(
        isDark = true,
        background = AmoledBlack,
        cardFill = DarkGlassFill,
        cardBorder = DarkGlassBorder,
        secondaryText = DarkTextSecondary,
        accent = ElectricBlue,
        accentSoft = ElectricBlue.copy(alpha = 0.16f),
        divider = Color(0x1CFFFFFF)
    )
}

private val RiseUpDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    secondary = ElectricBlueBright,
    onSecondary = Color.Black,
    background = AmoledBlack,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    error = StatusError,
    onError = Color.White
)

private val RiseUpLightColorScheme = lightColorScheme(
    primary = ElectricBlueLight,
    onPrimary = Color.White,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    error = StatusError,
    onError = Color.White
)

@Composable
fun RiseUpTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RiseUpDarkColorScheme else RiseUpLightColorScheme
    val glassTokens = if (darkTheme) {
        GlassTokens(
            isDark = true,
            background = AmoledBlack,
            cardFill = DarkGlassFill,
            cardBorder = DarkGlassBorder,
            secondaryText = DarkTextSecondary,
            accent = ElectricBlue,
            accentSoft = ElectricBlue.copy(alpha = 0.16f),
            divider = Color(0x1EFFFFFF)
        )
    } else {
        GlassTokens(
            isDark = false,
            background = LightCanvas,
            cardFill = LightGlassFill,
            cardBorder = LightGlassBorder,
            secondaryText = LightTextSecondary,
            accent = ElectricBlueLight,
            accentSoft = ElectricBlueLight.copy(alpha = 0.12f),
            divider = Color(0x140F172A)
        )
    }

    CompositionLocalProvider(LocalGlassTokens provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RiseUpTypography,
            content = content
        )
    }
}
