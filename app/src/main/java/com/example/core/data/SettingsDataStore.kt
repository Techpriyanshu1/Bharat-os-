package com.example.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.BharatAppId
import com.example.core.model.DesktopIconPosition
import com.example.core.model.DesktopLayoutMode
import com.example.core.model.OsAccentPreset
import com.example.core.model.OsSettings
import com.example.core.model.OsThemeMode
import com.example.core.model.SearchEngineOption
import com.example.core.model.TaskbarAlignment
import com.example.core.model.TerminalThemeOption
import com.example.core.model.WallpaperPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bharatDataStore: DataStore<Preferences> by preferencesDataStore(name = "bharat_os_prefs")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val DESKTOP_LAYOUT = stringPreferencesKey("desktop_layout")
        val TASKBAR_ALIGNMENT = stringPreferencesKey("taskbar_alignment")
        val TASKBAR_COMPACT = booleanPreferencesKey("taskbar_compact")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val BOOT_ANIMATION_ENABLED = booleanPreferencesKey("boot_animation_enabled")
        val AUTO_ENTER_DESKTOP = booleanPreferencesKey("auto_enter_desktop")
        val ICON_SIZE_SCALE = floatPreferencesKey("icon_size_scale")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val LANDSCAPE_MODE = booleanPreferencesKey("landscape_mode")
        val IMMERSIVE_FULLSCREEN = booleanPreferencesKey("immersive_fullscreen")
        val STARTUP_SOUND = booleanPreferencesKey("startup_sound")
        val NOTIFICATION_SOUND = booleanPreferencesKey("notification_sound")
        val APP_SOUNDS = booleanPreferencesKey("app_sounds")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val TERMINAL_THEME = stringPreferencesKey("terminal_theme")
        val TERMINAL_FONT_SP = intPreferencesKey("terminal_font_sp")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
        val CACHED_WEATHER = stringPreferencesKey("cached_weather")
        val PINNED_APPS = stringPreferencesKey("pinned_apps")
        val DESKTOP_SHORTCUTS = stringPreferencesKey("desktop_shortcuts")
        val ICON_POSITIONS = stringPreferencesKey("icon_positions")
    }

    val settingsFlow: Flow<OsSettings> = context.bharatDataStore.data.map { prefs ->
        OsSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { OsThemeMode.valueOf(it) }.getOrNull() }
                ?: OsThemeMode.DARK,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { OsAccentPreset.valueOf(it) }.getOrNull() }
                ?: OsAccentPreset.SAFFRON,
            wallpaper = prefs[Keys.WALLPAPER]?.let { name -> WallpaperPreset.entries.find { it.id == name } }
                ?: WallpaperPreset.MIDNIGHT_SILK,
            desktopLayout = prefs[Keys.DESKTOP_LAYOUT]?.let { runCatching { DesktopLayoutMode.valueOf(it) }.getOrNull() }
                ?: DesktopLayoutMode.CLASSIC_GRID,
            taskbarAlignment = prefs[Keys.TASKBAR_ALIGNMENT]?.let { runCatching { TaskbarAlignment.valueOf(it) }.getOrNull() }
                ?: TaskbarAlignment.CENTER,
            taskbarCompact = prefs[Keys.TASKBAR_COMPACT] ?: false,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            bootAnimationEnabled = prefs[Keys.BOOT_ANIMATION_ENABLED] ?: true,
            autoEnterDesktopAfterBoot = prefs[Keys.AUTO_ENTER_DESKTOP] ?: false,
            iconSizeScale = prefs[Keys.ICON_SIZE_SCALE] ?: 1.0f,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            landscapeDesktopMode = prefs[Keys.LANDSCAPE_MODE] ?: false,
            immersiveFullscreen = prefs[Keys.IMMERSIVE_FULLSCREEN] ?: false,
            startupSoundEnabled = prefs[Keys.STARTUP_SOUND] ?: true,
            notificationSoundEnabled = prefs[Keys.NOTIFICATION_SOUND] ?: true,
            appSoundsEnabled = prefs[Keys.APP_SOUNDS] ?: true,
            searchEngine = prefs[Keys.SEARCH_ENGINE]?.let { runCatching { SearchEngineOption.valueOf(it) }.getOrNull() }
                ?: SearchEngineOption.GOOGLE,
            terminalTheme = prefs[Keys.TERMINAL_THEME]?.let { runCatching { TerminalThemeOption.valueOf(it) }.getOrNull() }
                ?: TerminalThemeOption.BHARAT_MIDNIGHT,
            terminalFontSizeSp = prefs[Keys.TERMINAL_FONT_SP] ?: 13,
            weatherCity = prefs[Keys.WEATHER_CITY] ?: "New Delhi",
            weatherLat = prefs[Keys.WEATHER_LAT] ?: 28.6139,
            weatherLon = prefs[Keys.WEATHER_LON] ?: 77.2090,
            cachedWeatherSummary = prefs[Keys.CACHED_WEATHER] ?: ""
        )
    }

    val pinnedAppsFlow: Flow<List<BharatAppId>> = context.bharatDataStore.data.map { prefs ->
        val raw = prefs[Keys.PINNED_APPS]
        if (raw.isNullOrBlank()) {
            BharatAppId.entries.filter { it.pinnedByDefault }
        } else {
            raw.split(",").mapNotNull { token ->
                runCatching { BharatAppId.valueOf(token.trim()) }.getOrNull()
            }
        }
    }

    val desktopShortcutsFlow: Flow<List<BharatAppId>> = context.bharatDataStore.data.map { prefs ->
        val raw = prefs[Keys.DESKTOP_SHORTCUTS]
        if (raw.isNullOrBlank()) {
            BharatAppId.entries.filter { it.showOnDesktopByDefault }
        } else {
            raw.split(",").mapNotNull { token ->
                runCatching { BharatAppId.valueOf(token.trim()) }.getOrNull()
            }
        }
    }

    val iconPositionsFlow: Flow<Map<BharatAppId, DesktopIconPosition>> = context.bharatDataStore.data.map { prefs ->
        val raw = prefs[Keys.ICON_POSITIONS].orEmpty()
        if (raw.isBlank()) return@map emptyMap()
        buildMap {
            raw.split(";").forEach { entry ->
                val parts = entry.split(":")
                if (parts.size == 3) {
                    val app = runCatching { BharatAppId.valueOf(parts[0]) }.getOrNull()
                    val x = parts[1].toFloatOrNull()
                    val y = parts[2].toFloatOrNull()
                    if (app != null && x != null && y != null) {
                        put(app, DesktopIconPosition(app, x, y))
                    }
                }
            }
        }
    }

    suspend fun updateSettings(transform: (OsSettings) -> OsSettings) {
        context.bharatDataStore.edit { prefs ->
            val current = OsSettings(
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { OsThemeMode.valueOf(it) }.getOrNull() }
                    ?: OsThemeMode.DARK,
                accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { OsAccentPreset.valueOf(it) }.getOrNull() }
                    ?: OsAccentPreset.SAFFRON,
                wallpaper = prefs[Keys.WALLPAPER]?.let { name -> WallpaperPreset.entries.find { it.id == name } }
                    ?: WallpaperPreset.MIDNIGHT_SILK,
                desktopLayout = prefs[Keys.DESKTOP_LAYOUT]?.let { runCatching { DesktopLayoutMode.valueOf(it) }.getOrNull() }
                    ?: DesktopLayoutMode.CLASSIC_GRID,
                taskbarAlignment = prefs[Keys.TASKBAR_ALIGNMENT]?.let { runCatching { TaskbarAlignment.valueOf(it) }.getOrNull() }
                    ?: TaskbarAlignment.CENTER,
                taskbarCompact = prefs[Keys.TASKBAR_COMPACT] ?: false,
                animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
                bootAnimationEnabled = prefs[Keys.BOOT_ANIMATION_ENABLED] ?: true,
                autoEnterDesktopAfterBoot = prefs[Keys.AUTO_ENTER_DESKTOP] ?: false,
                iconSizeScale = prefs[Keys.ICON_SIZE_SCALE] ?: 1.0f,
                fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
                landscapeDesktopMode = prefs[Keys.LANDSCAPE_MODE] ?: false,
                immersiveFullscreen = prefs[Keys.IMMERSIVE_FULLSCREEN] ?: false,
                startupSoundEnabled = prefs[Keys.STARTUP_SOUND] ?: true,
                notificationSoundEnabled = prefs[Keys.NOTIFICATION_SOUND] ?: true,
                appSoundsEnabled = prefs[Keys.APP_SOUNDS] ?: true,
                searchEngine = prefs[Keys.SEARCH_ENGINE]?.let { runCatching { SearchEngineOption.valueOf(it) }.getOrNull() }
                    ?: SearchEngineOption.GOOGLE,
                terminalTheme = prefs[Keys.TERMINAL_THEME]?.let { runCatching { TerminalThemeOption.valueOf(it) }.getOrNull() }
                    ?: TerminalThemeOption.BHARAT_MIDNIGHT,
                terminalFontSizeSp = prefs[Keys.TERMINAL_FONT_SP] ?: 13,
                weatherCity = prefs[Keys.WEATHER_CITY] ?: "New Delhi",
                weatherLat = prefs[Keys.WEATHER_LAT] ?: 28.6139,
                weatherLon = prefs[Keys.WEATHER_LON] ?: 77.2090,
                cachedWeatherSummary = prefs[Keys.CACHED_WEATHER] ?: ""
            )
            val updated = transform(current)
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.ACCENT_PRESET] = updated.accentPreset.name
            prefs[Keys.WALLPAPER] = updated.wallpaper.id
            prefs[Keys.DESKTOP_LAYOUT] = updated.desktopLayout.name
            prefs[Keys.TASKBAR_ALIGNMENT] = updated.taskbarAlignment.name
            prefs[Keys.TASKBAR_COMPACT] = updated.taskbarCompact
            prefs[Keys.ANIMATIONS_ENABLED] = updated.animationsEnabled
            prefs[Keys.BOOT_ANIMATION_ENABLED] = updated.bootAnimationEnabled
            prefs[Keys.AUTO_ENTER_DESKTOP] = updated.autoEnterDesktopAfterBoot
            prefs[Keys.ICON_SIZE_SCALE] = updated.iconSizeScale
            prefs[Keys.FONT_SCALE] = updated.fontScale
            prefs[Keys.LANDSCAPE_MODE] = updated.landscapeDesktopMode
            prefs[Keys.IMMERSIVE_FULLSCREEN] = updated.immersiveFullscreen
            prefs[Keys.STARTUP_SOUND] = updated.startupSoundEnabled
            prefs[Keys.NOTIFICATION_SOUND] = updated.notificationSoundEnabled
            prefs[Keys.APP_SOUNDS] = updated.appSoundsEnabled
            prefs[Keys.SEARCH_ENGINE] = updated.searchEngine.name
            prefs[Keys.TERMINAL_THEME] = updated.terminalTheme.name
            prefs[Keys.TERMINAL_FONT_SP] = updated.terminalFontSizeSp
            prefs[Keys.WEATHER_CITY] = updated.weatherCity
            prefs[Keys.WEATHER_LAT] = updated.weatherLat
            prefs[Keys.WEATHER_LON] = updated.weatherLon
            prefs[Keys.CACHED_WEATHER] = updated.cachedWeatherSummary
        }
    }

    suspend fun setPinnedApps(apps: List<BharatAppId>) {
        context.bharatDataStore.edit { prefs ->
            prefs[Keys.PINNED_APPS] = apps.joinToString(",") { it.name }
        }
    }

    suspend fun setDesktopShortcuts(apps: List<BharatAppId>) {
        context.bharatDataStore.edit { prefs ->
            prefs[Keys.DESKTOP_SHORTCUTS] = apps.joinToString(",") { it.name }
        }
    }

    suspend fun saveIconPosition(appId: BharatAppId, x: Float, y: Float) {
        context.bharatDataStore.edit { prefs ->
            val map = mutableMapOf<BharatAppId, Pair<Float, Float>>()
            prefs[Keys.ICON_POSITIONS].orEmpty().split(";").forEach { entry ->
                val parts = entry.split(":")
                if (parts.size == 3) {
                    val app = runCatching { BharatAppId.valueOf(parts[0]) }.getOrNull()
                    val px = parts[1].toFloatOrNull()
                    val py = parts[2].toFloatOrNull()
                    if (app != null && px != null && py != null) map[app] = px to py
                }
            }
            map[appId] = x to y
            prefs[Keys.ICON_POSITIONS] = map.entries.joinToString(";") { "${it.key.name}:${it.value.first}:${it.value.second}" }
        }
    }

    suspend fun resetIconPositions() {
        context.bharatDataStore.edit { prefs ->
            prefs.remove(Keys.ICON_POSITIONS)
        }
    }
}
