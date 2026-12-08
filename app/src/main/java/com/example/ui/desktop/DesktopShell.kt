package com.example.ui.desktop

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.BharatAppId
import com.example.core.model.DesktopIconPosition
import com.example.core.model.DesktopLayoutMode
import com.example.core.model.OsSettings
import com.example.core.model.WindowSnapMode
import com.example.ui.theme.LocalBharatGlass
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopShell(osViewModel: OsViewModel) {
    val uiState by osViewModel.uiState.collectAsStateWithLifecycle()
    val settings by osViewModel.settings.collectAsStateWithLifecycle()
    val pinnedApps by osViewModel.pinnedApps.collectAsStateWithLifecycle()
    val desktopShortcuts by osViewModel.desktopShortcuts.collectAsStateWithLifecycle()
    val iconPositions by osViewModel.iconPositions.collectAsStateWithLifecycle()
    val notes by osViewModel.notes.collectAsStateWithLifecycle()
    val bookmarks by osViewModel.bookmarks.collectAsStateWithLifecycle()
    val recentFiles by osViewModel.recentFiles.collectAsStateWithLifecycle()

    val glass = LocalBharatGlass.current
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }

    var showContextMenu by remember { mutableStateOf(false) }
    var showQuickNoteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val hasAnyOverlay = uiState.isStartMenuOpen || uiState.isSearchOpen ||
        uiState.isQuickSettingsOpen || uiState.isNotificationCentreOpen || uiState.isAltTabOpen

    BackHandler(enabled = hasAnyOverlay || uiState.windows.any { !it.isMinimized }) {
        when {
            hasAnyOverlay -> osViewModel.closeAllOverlays()
            uiState.focusedWindowId != null -> osViewModel.minimizeWindow(uiState.focusedWindowId!!)
        }
    }

    val anyFullscreenWindow = uiState.windows.any {
        it.workspaceIndex == uiState.activeWorkspace && !it.isMinimized && it.snapMode == WindowSnapMode.FULLSCREEN
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when {
                        event.isAltPressed && event.key == Key.Tab -> {
                            osViewModel.cycleAltTab(openIfClosed = true)
                            true
                        }
                        event.isAltPressed && event.key == Key.F4 -> {
                            uiState.focusedWindowId?.let { osViewModel.closeWindow(it) }
                            true
                        }
                        event.isCtrlPressed && event.key == Key.K -> {
                            osViewModel.toggleSearchOverlay()
                            true
                        }
                        event.key == Key.Escape -> {
                            if (uiState.isAltTabOpen) {
                                osViewModel.dismissAltTab()
                            } else {
                                osViewModel.closeAllOverlays()
                            }
                            true
                        }
                        else -> false
                    }
                } else if (event.type == KeyEventType.KeyUp && event.key == Key.AltLeft && uiState.isAltTabOpen) {
                    osViewModel.commitAltTabSelection()
                    true
                } else false
            }
    ) {
        // Wallpaper Layer
        DesktopWallpaper(
            preset = settings.wallpaper,
            animationsEnabled = settings.animationsEnabled
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(if (settings.immersiveFullscreen) Modifier else Modifier.statusBarsPadding())
        ) {
            val isCompactWidth = maxWidth < 580.dp
            Column(modifier = Modifier.fillMaxSize()) {
            // Desktop Workspace Area
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { osViewModel.closeAllOverlays() },
                        onLongClick = { showContextMenu = true }
                    )
                    .testTag("desktop_workspace")
            ) {
                val areaWidthDp = maxWidth.value
                val areaHeightDp = maxHeight.value
                val isCompact = areaWidthDp < 580f

                // Desktop Icons Layer (hidden in Minimal Zen unless user taps Start)
                if (settings.desktopLayout != DesktopLayoutMode.MINIMAL_ZEN) {
                    DesktopIconsLayer(
                        shortcuts = desktopShortcuts,
                        iconPositions = iconPositions,
                        settings = settings,
                        areaWidthDp = areaWidthDp,
                        areaHeightDp = areaHeightDp,
                        onOpenApp = { app -> osViewModel.openApp(app) },
                        onSavePosition = { app, x, y -> osViewModel.saveDesktopIconPosition(app, x, y) },
                        onOpenContextMenu = { showContextMenu = true }
                    )
                }

                // Compact Dock layout quick bar at top of desktop
                if (settings.desktopLayout == DesktopLayoutMode.COMPACT_DOCK) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = glass.glassSurface,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .border(1.dp, glass.glassBorder, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pinnedApps.take(6).forEach { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { osViewModel.openApp(app) }
                                ) {
                                    Icon(app.icon, app.title, tint = app.accentColor, modifier = Modifier.size(26.dp))
                                    Text(app.title.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                // Multi-Window Compositor
                val workspaceWindows = uiState.windows
                    .filter { it.workspaceIndex == uiState.activeWorkspace }
                    .sortedBy { it.zIndex }

                workspaceWindows.forEach { win ->
                    androidx.compose.runtime.key(win.instanceId) {
                        DesktopWindowFrame(
                            window = win,
                            isFocused = win.instanceId == uiState.focusedWindowId,
                            areaWidthDp = areaWidthDp,
                            areaHeightDp = areaHeightDp,
                            animationsEnabled = settings.animationsEnabled,
                            onFocus = { osViewModel.focusWindow(win.instanceId) },
                            onMinimize = { osViewModel.minimizeWindow(win.instanceId) },
                            onToggleMaximize = { osViewModel.toggleMaximizeWindow(win.instanceId) },
                            onToggleFullscreen = { osViewModel.toggleFullscreenWindow(win.instanceId) },
                            onSnap = { mode -> osViewModel.snapWindow(win.instanceId, mode) },
                            onClose = { osViewModel.closeWindow(win.instanceId) },
                            onMove = { dx, dy -> osViewModel.moveWindow(win.instanceId, dx, dy, areaWidthDp, areaHeightDp) },
                            onResize = { dw, dh -> osViewModel.resizeWindow(win.instanceId, dw, dh, areaWidthDp, areaHeightDp) }
                        ) {
                            WindowContentRouter(window = win, osViewModel = osViewModel)
                        }
                    }
                }

                // Desktop Context Menu
                Box(modifier = Modifier.align(Alignment.Center)) {
                    DropdownMenu(
                        expanded = showContextMenu,
                        onDismissRequest = { showContextMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("New Quick Note") },
                            leadingIcon = { Icon(Icons.Rounded.EditNote, null) },
                            onClick = {
                                showContextMenu = false
                                showQuickNoteDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open Bharat Terminal") },
                            leadingIcon = { Icon(Icons.Rounded.Terminal, null) },
                            onClick = {
                                showContextMenu = false
                                osViewModel.openApp(BharatAppId.TERMINAL)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Switch Desktop Layout") },
                            leadingIcon = { Icon(Icons.Rounded.GridView, null) },
                            onClick = {
                                showContextMenu = false
                                val next = when (settings.desktopLayout) {
                                    DesktopLayoutMode.CLASSIC_GRID -> DesktopLayoutMode.COMPACT_DOCK
                                    DesktopLayoutMode.COMPACT_DOCK -> DesktopLayoutMode.MINIMAL_ZEN
                                    DesktopLayoutMode.MINIMAL_ZEN -> DesktopLayoutMode.CLASSIC_GRID
                                }
                                osViewModel.updateSettings { it.copy(desktopLayout = next) }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Reset Icon Positions") },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                            onClick = {
                                showContextMenu = false
                                osViewModel.resetDesktopIconPositions()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Personalize Desktop") },
                            leadingIcon = { Icon(Icons.Rounded.Palette, null) },
                            onClick = {
                                showContextMenu = false
                                osViewModel.openApp(BharatAppId.SETTINGS)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("System Monitor") },
                            leadingIcon = { Icon(Icons.Rounded.MonitorHeart, null) },
                            onClick = {
                                showContextMenu = false
                                osViewModel.openApp(BharatAppId.SYSTEM_MONITOR)
                            }
                        )
                    }
                }

                // Live Notification Banner Toast
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.statusBannerMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = glass.glassSurfaceStrong,
                        modifier = Modifier.border(1.dp, glass.accentPrimary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = uiState.statusBannerMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Taskbar (hidden only when a window is explicitly in Fullscreen mode)
            if (!anyFullscreenWindow) {
                val unreadCount = uiState.notifications.count { !it.isRead }
                BharatTaskbar(
                    settings = settings,
                    windows = uiState.windows,
                    focusedWindowId = uiState.focusedWindowId,
                    pinnedApps = pinnedApps,
                    activeWorkspace = uiState.activeWorkspace,
                    battery = uiState.battery,
                    network = uiState.network,
                    volumePercent = uiState.volumePercent,
                    unreadNotifications = unreadCount,
                    isStartOpen = uiState.isStartMenuOpen,
                    isCompactWidth = isCompactWidth,
                    onToggleStart = { osViewModel.toggleStartMenu() },
                    onToggleSearch = { osViewModel.toggleSearchOverlay() },
                    onSwitchWorkspace = { osViewModel.switchWorkspace(it) },
                    onAppIconClick = { osViewModel.openApp(it) },
                    onWindowTabClick = { win ->
                        if (win.instanceId == uiState.focusedWindowId && !win.isMinimized) {
                            osViewModel.minimizeWindow(win.instanceId)
                        } else {
                            osViewModel.focusWindow(win.instanceId)
                        }
                    },
                    onToggleQuickSettings = { osViewModel.toggleQuickSettings() },
                    onToggleNotifications = { osViewModel.toggleNotificationCentre() },
                    onOpenAltTab = { osViewModel.cycleAltTab(openIfClosed = true) },
                    onShowDesktop = { osViewModel.minimizeAllWindows() }
                )
            }
            }
        }

        // System Overlays
        StartMenuOverlay(
            visible = uiState.isStartMenuOpen,
            pinnedApps = pinnedApps,
            recentApps = uiState.recentApps,
            recentFiles = recentFiles,
            onOpenApp = { app, payload -> osViewModel.openApp(app, payload) },
            onTogglePin = { osViewModel.togglePinnedApp(it) },
            onReplayBoot = { osViewModel.replayBootScreen() },
            onClose = { osViewModel.closeAllOverlays() }
        )

        DesktopSearchOverlay(
            visible = uiState.isSearchOpen,
            query = uiState.searchQuery,
            notes = notes,
            bookmarks = bookmarks,
            recentFiles = recentFiles,
            onQueryChange = { osViewModel.updateSearchQuery(it) },
            onOpenApp = { app, payload -> osViewModel.openApp(app, payload) },
            onClose = { osViewModel.closeAllOverlays() }
        )

        QuickSettingsOverlay(
            visible = uiState.isQuickSettingsOpen,
            settings = settings,
            battery = uiState.battery,
            network = uiState.network,
            volumePercent = uiState.volumePercent,
            onVolumeChange = { osViewModel.setVolumePercent(it) },
            onUpdateSettings = { osViewModel.updateSettings(it) },
            onOpenSettingsApp = { osViewModel.openApp(BharatAppId.SETTINGS) },
            onClose = { osViewModel.closeAllOverlays() }
        )

        NotificationCentreOverlay(
            visible = uiState.isNotificationCentreOpen,
            notifications = uiState.notifications,
            onClearAll = { osViewModel.clearNotifications() },
            onOpenSourceApp = { osViewModel.openApp(it) },
            onClose = { osViewModel.closeAllOverlays() }
        )

        AltTabSwitcherOverlay(
            visible = uiState.isAltTabOpen,
            windows = uiState.windows,
            selectedIndex = uiState.altTabIndex,
            onSelectWindow = {
                osViewModel.dismissAltTab()
                osViewModel.focusWindow(it.instanceId)
            },
            onDismiss = { osViewModel.dismissAltTab() }
        )
    }

    if (showQuickNoteDialog) {
        var qTitle by remember { mutableStateOf("") }
        var qBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuickNoteDialog = false },
            title = { Text("Quick Desktop Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qTitle, onValueChange = { qTitle = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = qBody, onValueChange = { qBody = it }, label = { Text("Note") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (qTitle.isNotBlank() || qBody.isNotBlank()) {
                        osViewModel.createQuickNote(qTitle.ifBlank { "Quick Note" }, qBody)
                    }
                    showQuickNoteDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showQuickNoteDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesktopIconsLayer(
    shortcuts: List<BharatAppId>,
    iconPositions: Map<BharatAppId, DesktopIconPosition>,
    settings: OsSettings,
    areaWidthDp: Float,
    areaHeightDp: Float,
    onOpenApp: (BharatAppId) -> Unit,
    onSavePosition: (BharatAppId, Float, Float) -> Unit,
    onOpenContextMenu: () -> Unit
) {
    val glass = LocalBharatGlass.current
    val density = LocalDensity.current
    val cellW = 86f * settings.iconSizeScale
    val cellH = 92f * settings.iconSizeScale
    val rowsPerCol = ((areaHeightDp - 24f) / cellH).toInt().coerceAtLeast(3)

    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        shortcuts.forEachIndexed { index, app ->
            val defaultCol = index / rowsPerCol
            val defaultRow = index % rowsPerCol
            val defaultX = defaultCol * cellW
            val defaultY = defaultRow * cellH

            val saved = iconPositions[app]
            var posX by remember(app, saved) { mutableFloatStateOf(saved?.offsetX ?: defaultX) }
            var posY by remember(app, saved) { mutableFloatStateOf(saved?.offsetY ?: defaultY) }

            Column(
                modifier = Modifier
                    .offset {
                        with(density) {
                            IntOffset(
                                posX.coerceIn(0f, (areaWidthDp - 90f).coerceAtLeast(0f)).dp.roundToPx(),
                                posY.coerceIn(0f, (areaHeightDp - 96f).coerceAtLeast(0f)).dp.roundToPx()
                            )
                        }
                    }
                    .width((80 * settings.iconSizeScale).dp)
                    .clip(RoundedCornerShape(14.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .pointerInput(app) {
                        detectDragGestures(
                            onDragEnd = { onSavePosition(app, posX, posY) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                with(density) {
                                    posX = (posX + dragAmount.x.toDp().value).coerceIn(0f, (areaWidthDp - 90f).coerceAtLeast(0f))
                                    posY = (posY + dragAmount.y.toDp().value).coerceIn(0f, (areaHeightDp - 96f).coerceAtLeast(0f))
                                }
                            }
                        )
                    }
                    .combinedClickable(
                        onClick = { onOpenApp(app) },
                        onLongClick = onOpenContextMenu
                    )
                    .padding(6.dp)
                    .testTag("desktop_icon_${app.name}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size((48 * settings.iconSizeScale).dp)
                        .shadow(6.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.glassSurface)
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = app.icon,
                        contentDescription = app.title,
                        tint = app.accentColor,
                        modifier = Modifier.size((28 * settings.iconSizeScale).dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = app.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = (11f * settings.fontScale).sp,
                    fontWeight = FontWeight.Medium,
                    color = glass.desktopText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(glass.desktopTextShadow.copy(alpha = 0.25f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}
