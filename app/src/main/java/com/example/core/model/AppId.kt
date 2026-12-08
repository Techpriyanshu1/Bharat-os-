package com.example.core.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppCategory(val label: String) {
    SYSTEM("System"),
    INTERNET("Internet"),
    PRODUCTIVITY("Productivity"),
    UTILITIES("Utilities"),
    MEDIA("Media"),
    DEVELOPER("Developer")
}

enum class BharatAppId(
    val title: String,
    val subtitle: String,
    val category: AppCategory,
    val icon: ImageVector,
    val accentHex: Long,
    val defaultWidthDp: Float = 640f,
    val defaultHeightDp: Float = 460f,
    val pinnedByDefault: Boolean = false,
    val showOnDesktopByDefault: Boolean = false
) {
    BROWSER(
        title = "Bharat Browser",
        subtitle = "WebView Internet Browser",
        category = AppCategory.INTERNET,
        icon = Icons.Rounded.Language,
        accentHex = 0xFF2563EB,
        defaultWidthDp = 760f,
        defaultHeightDp = 520f,
        pinnedByDefault = true,
        showOnDesktopByDefault = true
    ),
    TERMINAL(
        title = "Bharat Terminal",
        subtitle = "Android Shell & SSH Client",
        category = AppCategory.DEVELOPER,
        icon = Icons.Rounded.Terminal,
        accentHex = 0xFF10B981,
        defaultWidthDp = 700f,
        defaultHeightDp = 480f,
        pinnedByDefault = true,
        showOnDesktopByDefault = true
    ),
    FILE_EXPLORER(
        title = "File Explorer",
        subtitle = "Internal & SAF Storage",
        category = AppCategory.SYSTEM,
        icon = Icons.Rounded.FolderOpen,
        accentHex = 0xFFF59E0B,
        defaultWidthDp = 720f,
        defaultHeightDp = 500f,
        pinnedByDefault = true,
        showOnDesktopByDefault = true
    ),
    TEXT_EDITOR(
        title = "Text Editor",
        subtitle = "Code & Plain Text Editor",
        category = AppCategory.PRODUCTIVITY,
        icon = Icons.Rounded.Description,
        accentHex = 0xFF6366F1,
        defaultWidthDp = 640f,
        defaultHeightDp = 460f
    ),
    NOTES(
        title = "Bharat Notes",
        subtitle = "Persistent Sticky & Rich Notes",
        category = AppCategory.PRODUCTIVITY,
        icon = Icons.Rounded.EditNote,
        accentHex = 0xFFEC4899,
        defaultWidthDp = 600f,
        defaultHeightDp = 460f,
        pinnedByDefault = true,
        showOnDesktopByDefault = true
    ),
    CALCULATOR(
        title = "Calculator",
        subtitle = "Standard & Scientific",
        category = AppCategory.UTILITIES,
        icon = Icons.Rounded.Calculate,
        accentHex = 0xFF0EA5E9,
        defaultWidthDp = 380f,
        defaultHeightDp = 520f
    ),
    CALENDAR(
        title = "Calendar",
        subtitle = "Schedule & Events",
        category = AppCategory.PRODUCTIVITY,
        icon = Icons.Rounded.CalendarMonth,
        accentHex = 0xFFEF4444,
        defaultWidthDp = 620f,
        defaultHeightDp = 480f
    ),
    CLOCK(
        title = "Clock",
        subtitle = "World Clock & Alarms",
        category = AppCategory.UTILITIES,
        icon = Icons.Rounded.Schedule,
        accentHex = 0xFF8B5CF6,
        defaultWidthDp = 520f,
        defaultHeightDp = 440f
    ),
    STOPWATCH(
        title = "Stopwatch",
        subtitle = "Precision Lap Timer",
        category = AppCategory.UTILITIES,
        icon = Icons.Rounded.Timer,
        accentHex = 0xFF14B8A6,
        defaultWidthDp = 420f,
        defaultHeightDp = 440f
    ),
    TIMER(
        title = "Timer",
        subtitle = "Countdown & Presets",
        category = AppCategory.UTILITIES,
        icon = Icons.Rounded.HourglassBottom,
        accentHex = 0xFFF97316,
        defaultWidthDp = 420f,
        defaultHeightDp = 460f
    ),
    IMAGE_VIEWER(
        title = "Image Viewer",
        subtitle = "Zoom, Pan & Gallery",
        category = AppCategory.MEDIA,
        icon = Icons.Rounded.Image,
        accentHex = 0xFF06B6D4,
        defaultWidthDp = 640f,
        defaultHeightDp = 480f
    ),
    MEDIA_PLAYER(
        title = "Media Player",
        subtitle = "Audio & Video Player",
        category = AppCategory.MEDIA,
        icon = Icons.Rounded.PlayCircle,
        accentHex = 0xFFE11D48,
        defaultWidthDp = 620f,
        defaultHeightDp = 480f
    ),
    DOWNLOAD_MANAGER(
        title = "Download Manager",
        subtitle = "Active & Completed Downloads",
        category = AppCategory.INTERNET,
        icon = Icons.Rounded.Download,
        accentHex = 0xFF3B82F6,
        defaultWidthDp = 620f,
        defaultHeightDp = 450f
    ),
    SETTINGS(
        title = "Bharat Settings",
        subtitle = "Personalization & System",
        category = AppCategory.SYSTEM,
        icon = Icons.Rounded.Settings,
        accentHex = 0xFF64748B,
        defaultWidthDp = 720f,
        defaultHeightDp = 520f,
        pinnedByDefault = true,
        showOnDesktopByDefault = true
    ),
    SYSTEM_MONITOR(
        title = "System Monitor",
        subtitle = "Memory, Storage, Battery & Net",
        category = AppCategory.SYSTEM,
        icon = Icons.Rounded.MonitorHeart,
        accentHex = 0xFF22C55E,
        defaultWidthDp = 680f,
        defaultHeightDp = 500f,
        showOnDesktopByDefault = true
    ),
    TASK_INFO(
        title = "Task Information",
        subtitle = "Open Windows & Processes",
        category = AppCategory.SYSTEM,
        icon = Icons.Rounded.ListAlt,
        accentHex = 0xFFA855F7,
        defaultWidthDp = 620f,
        defaultHeightDp = 460f
    ),
    APP_MANAGER(
        title = "Application Manager",
        subtitle = "Installed Android & OS Apps",
        category = AppCategory.SYSTEM,
        icon = Icons.Rounded.Apps,
        accentHex = 0xFF0284C7,
        defaultWidthDp = 660f,
        defaultHeightDp = 500f
    ),
    PDF_VIEWER(
        title = "PDF Viewer",
        subtitle = "Native Android PdfRenderer",
        category = AppCategory.PRODUCTIVITY,
        icon = Icons.Rounded.PictureAsPdf,
        accentHex = 0xFFDC2626,
        defaultWidthDp = 660f,
        defaultHeightDp = 520f
    ),
    WEATHER(
        title = "Bharat Weather",
        subtitle = "Live Open-Meteo Forecast",
        category = AppCategory.UTILITIES,
        icon = Icons.Rounded.Cloud,
        accentHex = 0xFF38BDF8,
        defaultWidthDp = 580f,
        defaultHeightDp = 480f,
        showOnDesktopByDefault = true
    ),
    APP_STORE(
        title = "Bharat Store",
        subtitle = "Modular Apps & Package Hub",
        category = AppCategory.SYSTEM,
        icon = Icons.Rounded.ShoppingBag,
        accentHex = 0xFFFF9933,
        defaultWidthDp = 720f,
        defaultHeightDp = 520f,
        pinnedByDefault = true,
        showOnDesktopByDefault = true
    ),
    EXE_COMPATIBILITY(
        title = "EXE Compatibility",
        subtitle = "Windows PE Inspector & Runtime",
        category = AppCategory.DEVELOPER,
        icon = Icons.Rounded.Memory,
        accentHex = 0xFF7C3AED,
        defaultWidthDp = 680f,
        defaultHeightDp = 500f,
        showOnDesktopByDefault = true
    );

    val accentColor: Color get() = Color(accentHex)
}
