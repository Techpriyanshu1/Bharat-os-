package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.model.OsAccentPreset
import com.example.core.model.OsSettings
import com.example.core.model.OsThemeMode

data class BharatGlassPalette(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val windowChrome: Color,
    val desktopText: Color,
    val desktopTextShadow: Color,
    val accentPrimary: Color,
    val accentSecondary: Color
)

val LocalBharatGlass = staticCompositionLocalOf {
    BharatGlassPalette(
        isDark = true,
        glassSurface = Color(0xCC0F172A),
        glassSurfaceStrong = Color(0xEB0B1222),
        glassBorder = Color(0x33FFFFFF),
        windowChrome = Color(0xE6111B33),
        desktopText = Color.White,
        desktopTextShadow = Color(0x99000000),
        accentPrimary = BharatSaffron,
        accentSecondary = BharatEmerald
    )
}

private val BharatShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BharatOsTheme(
    settings: OsSettings,
    batteryLevelPercent: Int = 100,
    isCharging: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        OsThemeMode.DARK -> true
        OsThemeMode.LIGHT -> false
        OsThemeMode.SYSTEM -> systemDark
        OsThemeMode.BATTERY_AWARE -> {
            if (!isCharging && batteryLevelPercent <= 35) true else systemDark
        }
    }

    val accent: OsAccentPreset = settings.accentPreset

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = accent.primary,
            onPrimary = Color(0xFF070B14),
            primaryContainer = accent.primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFF8FAFC),
            secondary = accent.secondary,
            onSecondary = Color(0xFF070B14),
            secondaryContainer = accent.secondary.copy(alpha = 0.20f),
            onSecondaryContainer = Color(0xFFE2E8F0),
            tertiary = BharatChakraBlue,
            background = BharatNavyDeep,
            onBackground = BharatWhite,
            surface = BharatNavySurface,
            onSurface = BharatWhite,
            surfaceVariant = BharatNavyElevated,
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0x33CBD5E1),
            outlineVariant = Color(0x1ACBD5E1)
        )
    } else {
        lightColorScheme(
            primary = accent.primary,
            onPrimary = Color.White,
            primaryContainer = accent.primary.copy(alpha = 0.16f),
            onPrimaryContainer = BharatInkDark,
            secondary = accent.secondary,
            onSecondary = Color.White,
            secondaryContainer = accent.secondary.copy(alpha = 0.14f),
            onSecondaryContainer = BharatInkDark,
            tertiary = BharatChakraBlue,
            background = BharatIvory,
            onBackground = BharatInkDark,
            surface = Color.White,
            onSurface = BharatInkDark,
            surfaceVariant = BharatSandstone,
            onSurfaceVariant = BharatInkMuted,
            outline = Color(0x33475569),
            outlineVariant = Color(0x1A475569)
        )
    }

    val glassPalette = if (useDark) {
        BharatGlassPalette(
            isDark = true,
            glassSurface = Color(0xC70E1629),
            glassSurfaceStrong = Color(0xEB0A101F),
            glassBorder = Color(0x2EFFFFFF),
            windowChrome = Color(0xE0111A30),
            desktopText = Color(0xFFF8FAFC),
            desktopTextShadow = Color(0xAA000000),
            accentPrimary = accent.primary,
            accentSecondary = accent.secondary
        )
    } else {
        BharatGlassPalette(
            isDark = false,
            glassSurface = Color(0xD9FFFFFF),
            glassSurfaceStrong = Color(0xF2F8FAFC),
            glassBorder = Color(0x2B0F172A),
            windowChrome = Color(0xEBFFFFFF),
            desktopText = if (settings.wallpaper.isLightBackground) Color(0xFF0F172A) else Color(0xFFF8FAFC),
            desktopTextShadow = if (settings.wallpaper.isLightBackground) Color(0x44FFFFFF) else Color(0xAA000000),
            accentPrimary = accent.primary,
            accentSecondary = accent.secondary
        )
    }

    CompositionLocalProvider(LocalBharatGlass provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = bharatTypography(settings.fontScale),
            shapes = BharatShapes,
            content = content
        )
    }
}
