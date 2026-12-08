package com.example.core.model

enum class WindowSnapMode {
    NONE,
    LEFT_HALF,
    RIGHT_HALF,
    MAXIMIZED,
    FULLSCREEN
}

data class WindowLaunchPayload(
    val filePath: String? = null,
    val contentUri: String? = null,
    val url: String? = null,
    val titleOverride: String? = null
)

data class DesktopWindow(
    val instanceId: String,
    val appId: BharatAppId,
    val title: String,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val restoreXDp: Float = xDp,
    val restoreYDp: Float = yDp,
    val restoreWidthDp: Float = widthDp,
    val restoreHeightDp: Float = heightDp,
    val zIndex: Int,
    val isMinimized: Boolean = false,
    val snapMode: WindowSnapMode = WindowSnapMode.NONE,
    val workspaceIndex: Int = 0,
    val payload: WindowLaunchPayload? = null
) {
    val isMaximizedOrFullscreen: Boolean
        get() = snapMode == WindowSnapMode.MAXIMIZED || snapMode == WindowSnapMode.FULLSCREEN
}
