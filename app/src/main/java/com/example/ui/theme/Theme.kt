package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val SohbaLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = GoldSecondary,
    onSecondary = GoldOnSecondary,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldOnContainer,
    tertiary = TealTertiary,
    onTertiary = TealOnTertiary,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = TealOnContainer,
    background = AlabasterBackground,
    onBackground = SanctuaryOnSurface,
    surface = AlabasterSurface,
    onSurface = SanctuaryOnSurface,
    surfaceVariant = AlabasterSurfaceContainer,
    onSurfaceVariant = SanctuaryOnSurfaceVariant,
    surfaceContainerLowest = AlabasterSurfaceLowest,
    surfaceContainerLow = AlabasterSurfaceLow,
    surfaceContainer = AlabasterSurfaceContainer,
    surfaceContainerHigh = AlabasterSurfaceHigh,
    surfaceContainerHighest = AlabasterSurfaceHighest,
    outline = SanctuaryOutline,
    outlineVariant = SanctuaryOutlineVariant,
    error = MissedAmber,
    onError = Color.White
)

private val SohbaDarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkGoldSecondary,
    onSecondary = DarkGoldOnSecondary,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = DarkGoldOnContainer,
    tertiary = DarkTealTertiary,
    onTertiary = DarkTealOnTertiary,
    tertiaryContainer = DarkTealContainer,
    onTertiaryContainer = DarkTealOnContainer,
    background = NightBackground,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    surfaceVariant = NightSurfaceContainer,
    onSurfaceVariant = NightOnSurfaceVariant,
    surfaceContainerLowest = NightSurfaceLowest,
    surfaceContainerLow = NightSurfaceLow,
    surfaceContainer = NightSurfaceContainer,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = NightSurfaceHighest,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = Color(0xFFFFB4A3),
    onError = Color(0xFF561E11)
)

private val SohbaHighContrastLight = SohbaLightColorScheme.copy(
    primary = Color(0xFF034435),
    onSurface = Color(0xFF000000),
    onSurfaceVariant = Color(0xFF1F2D27),
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    outline = Color(0xFF284239)
)

private val SohbaHighContrastDark = SohbaDarkColorScheme.copy(
    primary = Color(0xFF9DF2D8),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFD5E6DF),
    background = Color(0xFF000000),
    surface = Color(0xFF07110E),
    outline = Color(0xFF9DF2D8)
)

val SohbaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun SohbaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    fontScale: Float = 1f,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = when {
        highContrast && isDark -> SohbaHighContrastDark
        highContrast && !isDark -> SohbaHighContrastLight
        isDark -> SohbaDarkColorScheme
        else -> SohbaLightColorScheme
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colors,
            typography = buildSohbaTypography(fontScale),
            shapes = SohbaShapes,
            content = content
        )
    }
}
