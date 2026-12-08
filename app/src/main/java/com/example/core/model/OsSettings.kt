package com.example.core.model

import androidx.compose.ui.graphics.Color

enum class OsThemeMode(val label: String) {
    SYSTEM("System Default"),
    DARK("Dark Midnight"),
    LIGHT("Light Sandstone"),
    BATTERY_AWARE("Battery-Aware Auto")
}

enum class OsAccentPreset(val label: String, val primary: Color, val secondary: Color) {
    SAFFRON("Bharat Saffron", Color(0xFFFF9933), Color(0xFF138808)),
    CHAKRA_BLUE("Ashoka Cobalt", Color(0xFF2563EB), Color(0xFF38BDF8)),
    EMERALD("Peacock Emerald", Color(0xFF10B981), Color(0xFF0EA5E9)),
    LOTUS_ROSE("Lotus Crimson", Color(0xFFE11D48), Color(0xFFF59E0B)),
    INDIGO("Himalayan Indigo", Color(0xFF6366F1), Color(0xFFEC4899))
}

enum class WallpaperPreset(val id: String, val label: String, val isLightBackground: Boolean) {
    MIDNIGHT_SILK("midnight_silk", "Chakra Midnight", false),
    HIMALAYAN_DAWN("himalayan_dawn", "Himalayan Dawn", false),
    JAIPUR_TERRACOTTA("jaipur_terracotta", "Jaipur Terracotta", true),
    TRICOLOUR_AURORA("tricolour_aurora", "Tricolour Aurora (Live)", false),
    KERALA_LAGOON("kerala_lagoon", "Kerala Lagoon (Live)", false)
}

enum class DesktopLayoutMode(val label: String) {
    CLASSIC_GRID("Classic Desktop Grid"),
    COMPACT_DOCK("Focused Dock Workspace"),
    MINIMAL_ZEN("Minimal Zen Desktop")
}

enum class TaskbarAlignment(val label: String) {
    CENTER("Centered (Win 11)"),
    LEFT("Left Aligned (Linux)")
}

enum class SearchEngineOption(val label: String, val searchUrlTemplate: String) {
    GOOGLE("Google", "https://www.google.com/search?q=%s"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    BING("Bing", "https://www.bing.com/search?q=%s"),
    WIKIPEDIA("Wikipedia", "https://en.wikipedia.org/wiki/Special:Search?search=%s")
}

enum class TerminalThemeOption(
    val label: String,
    val background: Color,
    val foreground: Color,
    val promptColor: Color,
    val errorColor: Color
) {
    BHARAT_MIDNIGHT(
        "Bharat Midnight",
        Color(0xFF090E1A),
        Color(0xFFE2E8F0),
        Color(0xFFFF9933),
        Color(0xFFF87171)
    ),
    MATRIX_EMERALD(
        "Emerald Console",
        Color(0xFF04140B),
        Color(0xFFD1FAE5),
        Color(0xFF34D399),
        Color(0xFFFB7185)
    ),
    SOLARIZED_DARK(
        "Solarized Dark",
        Color(0xFF002B36),
        Color(0xFF93A1A1),
        Color(0xFF268BD2),
        Color(0xFFDC322F)
    ),
    PAPER_LIGHT(
        "Paper Light",
        Color(0xFFF8FAFC),
        Color(0xFF0F172A),
        Color(0xFF1D4ED8),
        Color(0xFFDC2626)
    )
}

data class OsSettings(
    val themeMode: OsThemeMode = OsThemeMode.DARK,
    val accentPreset: OsAccentPreset = OsAccentPreset.SAFFRON,
    val wallpaper: WallpaperPreset = WallpaperPreset.MIDNIGHT_SILK,
    val desktopLayout: DesktopLayoutMode = DesktopLayoutMode.CLASSIC_GRID,
    val taskbarAlignment: TaskbarAlignment = TaskbarAlignment.CENTER,
    val taskbarCompact: Boolean = false,
    val animationsEnabled: Boolean = true,
    val bootAnimationEnabled: Boolean = true,
    val autoEnterDesktopAfterBoot: Boolean = false,
    val iconSizeScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val landscapeDesktopMode: Boolean = false,
    val immersiveFullscreen: Boolean = false,
    val startupSoundEnabled: Boolean = true,
    val notificationSoundEnabled: Boolean = true,
    val appSoundsEnabled: Boolean = true,
    val searchEngine: SearchEngineOption = SearchEngineOption.GOOGLE,
    val terminalTheme: TerminalThemeOption = TerminalThemeOption.BHARAT_MIDNIGHT,
    val terminalFontSizeSp: Int = 13,
    val weatherCity: String = "New Delhi",
    val weatherLat: Double = 28.6139,
    val weatherLon: Double = 77.2090,
    val cachedWeatherSummary: String = ""
)
