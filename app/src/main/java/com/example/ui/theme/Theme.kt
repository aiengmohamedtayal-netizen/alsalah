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
import com.example.domain.model.ThemeMode

private val AlSalahDarkColorScheme = darkColorScheme(
    primary = LuminousGold,
    onPrimary = DeepObsidianEmerald,
    primaryContainer = SoftGoldContainer,
    onPrimaryContainer = LuminousGold,
    secondary = MintJade,
    onSecondary = DeepObsidianEmerald,
    secondaryContainer = JadeContainer,
    onSecondaryContainer = WarmIvory,
    tertiary = AntiqueGold,
    onTertiary = DeepObsidianEmerald,
    background = DeepObsidianEmerald,
    onBackground = WarmIvory,
    surface = SanctuarySurface,
    onSurface = WarmIvory,
    surfaceVariant = SanctuarySurfaceHigh,
    onSurfaceVariant = MutedSage,
    surfaceContainerLow = SanctuarySurface,
    surfaceContainer = SanctuarySurfaceHigh,
    surfaceContainerHigh = SanctuarySurfaceHighest,
    outline = SubtleGoldBorder,
    outlineVariant = Color(0x26A2B8AE),
    error = WarmCoralError,
    onError = DeepObsidianEmerald
)

private val AlSalahLightColorScheme = lightColorScheme(
    primary = DeepRoyalEmerald,
    onPrimary = Color.White,
    primaryContainer = DeepEmeraldContainer,
    onPrimaryContainer = DeepRoyalEmerald,
    secondary = BurnishedGold,
    onSecondary = Color.White,
    secondaryContainer = LightGoldContainer,
    onSecondaryContainer = DeepCharcoalInk,
    tertiary = BurnishedGold,
    onTertiary = Color.White,
    background = WarmParchment,
    onBackground = DeepCharcoalInk,
    surface = SoftAlabaster,
    onSurface = DeepCharcoalInk,
    surfaceVariant = TintedCream,
    onSurfaceVariant = MutedForestInk,
    surfaceContainerLow = SoftAlabaster,
    surfaceContainer = TintedCream,
    surfaceContainerHigh = Color(0xFFE6DFCF),
    outline = LightOutline,
    outlineVariant = Color(0x2411211C),
    error = DeepCrimsonError,
    onError = Color.White
)

private val AlSalahShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AlSalahTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) AlSalahDarkColorScheme else AlSalahLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AlSalahTypography,
            shapes = AlSalahShapes,
            content = content
        )
    }
}
