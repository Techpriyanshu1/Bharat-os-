package com.example.ui.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.BookmarkEntity
import com.example.core.data.NoteEntity
import com.example.core.data.RecentFileEntity
import com.example.core.model.AppCategory
import com.example.core.model.BharatAppId
import com.example.core.model.DesktopWindow
import com.example.core.model.OsAccentPreset
import com.example.core.model.OsNotification
import com.example.core.model.OsSettings
import com.example.core.model.OsThemeMode
import com.example.core.model.TaskbarAlignment
import com.example.core.model.WindowLaunchPayload
import com.example.core.system.BatterySnapshot
import com.example.core.system.NetworkSnapshot
import com.example.ui.components.BharatLogo
import com.example.ui.theme.LocalBharatGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BharatTaskbar(
    settings: OsSettings,
    windows: List<DesktopWindow>,
    focusedWindowId: String?,
    pinnedApps: List<BharatAppId>,
    activeWorkspace: Int,
    battery: BatterySnapshot,
    network: NetworkSnapshot,
    volumePercent: Int,
    unreadNotifications: Int,
    isStartOpen: Boolean,
    isCompactWidth: Boolean,
    onToggleStart: () -> Unit,
    onToggleSearch: () -> Unit,
    onSwitchWorkspace: (Int) -> Unit,
    onAppIconClick: (BharatAppId) -> Unit,
    onWindowTabClick: (DesktopWindow) -> Unit,
    onToggleQuickSettings: () -> Unit,
    onToggleNotifications: () -> Unit,
    onOpenAltTab: () -> Unit,
    onShowDesktop: () -> Unit
) {
    val glass = LocalBharatGlass.current
    val taskbarHeight = if (settings.taskbarCompact) 48.dp else 56.dp

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }
    val timeText = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val dateText = remember(now) { SimpleDateFormat("dd MMM", Locale.getDefault()).format(now) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .height(taskbarHeight)
            .border(1.dp, glass.glassBorder, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = glass.glassSurfaceStrong,
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (settings.taskbarAlignment == TaskbarAlignment.CENTER && !isCompactWidth) {
                // Workspace switcher on left
                WorkspacePill(
                    activeWorkspace = activeWorkspace,
                    onSwitchWorkspace = onSwitchWorkspace
                )
                Spacer(modifier = Modifier.weight(1f))
            }

            // Start Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isStartOpen) glass.accentPrimary.copy(alpha = 0.25f) else Color.Transparent)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = onToggleStart)
                    .testTag("start_button"),
                contentAlignment = Alignment.Center
            ) {
                BharatLogo(modifier = Modifier.size(28.dp), glowAlpha = if (isStartOpen) 1f else 0.45f)
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Search Trigger
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = onToggleSearch)
                    .testTag("taskbar_search_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search Bharat OS",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Task Switcher button (Alt+Tab)
            if (windows.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onOpenAltTab)
                        .testTag("task_switcher_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Switch Apps (Alt+Tab)",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Pinned & Running Windows Strip
            val openWindowsInWs = windows.filter { it.workspaceIndex == activeWorkspace }
            val pinnedOnly = pinnedApps.filter { app -> openWindowsInWs.none { it.appId == app } }

            Row(
                modifier = Modifier
                    .weight(if (settings.taskbarAlignment == TaskbarAlignment.LEFT || isCompactWidth) 1f else 0.01f, fill = false)
                    .widthIn(max = if (isCompactWidth) 200.dp else 460.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                openWindowsInWs.forEach { win ->
                    val isFocused = win.instanceId == focusedWindowId && !win.isMinimized
                    TaskbarAppButton(
                        appId = win.appId,
                        isRunning = true,
                        isFocused = isFocused,
                        onClick = { onWindowTabClick(win) }
                    )
                }
                pinnedOnly.take(if (isCompactWidth) 3 else 6).forEach { app ->
                    TaskbarAppButton(
                        appId = app,
                        isRunning = false,
                        isFocused = false,
                        onClick = { onAppIconClick(app) }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // System Tray
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .clickable(onClick = onToggleQuickSettings)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("quick_settings_trigger"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (network.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = network.transportLabel,
                    tint = if (network.isConnected) MaterialTheme.colorScheme.onSurface else Color(0xFFEF4444),
                    modifier = Modifier.size(16.dp)
                )
                if (!isCompactWidth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Volume $volumePercent%",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Icon(
                    imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                    contentDescription = "Battery ${battery.levelPercent}%",
                    tint = if (battery.levelPercent <= 20 && !battery.isCharging) Color(0xFFEF4444) else Color(0xFF10B981),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${battery.levelPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Clock + Notifications trigger
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleNotifications)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("notification_tray_trigger"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!settings.taskbarCompact) {
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Box {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Notification Centre",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    if (unreadNotifications > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(glass.accentPrimary)
                        )
                    }
                }
            }

            // Show Desktop sliver
            if (!isCompactWidth) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.outline)
                        .clickable(onClick = onShowDesktop)
                )
            }
        }
    }
}

@Composable
private fun WorkspacePill(
    activeWorkspace: Int,
    onSwitchWorkspace: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(0, 1).forEach { idx ->
            val selected = activeWorkspace == idx
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) LocalBharatGlass.current.accentPrimary else Color.Transparent)
                    .clickable { onSwitchWorkspace(idx) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "D${idx + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color(0xFF0A0F1D) else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TaskbarAppButton(
    appId: BharatAppId,
    isRunning: Boolean,
    isFocused: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalBharatGlass.current
    Column(
        modifier = Modifier
            .size(width = 40.dp, height = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isFocused -> glass.accentPrimary.copy(alpha = 0.22f)
                    isRunning -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    else -> Color.Transparent
                }
            )
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Icon(
            imageVector = appId.icon,
            contentDescription = appId.title,
            tint = appId.accentColor,
            modifier = Modifier.size(21.dp)
        )
        Box(
            modifier = Modifier
                .width(if (isFocused) 18.dp else if (isRunning) 8.dp else 0.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isFocused) glass.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
        )
    }
}

@Composable
fun StartMenuOverlay(
    visible: Boolean,
    pinnedApps: List<BharatAppId>,
    recentApps: List<BharatAppId>,
    recentFiles: List<RecentFileEntity>,
    onOpenApp: (BharatAppId, WindowLaunchPayload?) -> Unit,
    onTogglePin: (BharatAppId) -> Unit,
    onReplayBoot: () -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalBharatGlass.current
    var filterQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 4 },
        exit = fadeOut() + slideOutVertically { it / 4 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClose),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .padding(12.dp)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .height(520.dp)
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(22.dp))
                    .clickable(enabled = false, onClick = {})
                    .testTag("start_menu_panel"),
                shape = RoundedCornerShape(22.dp),
                color = glass.glassSurfaceStrong,
                tonalElevation = 10.dp
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    // Header + Search
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BharatLogo(modifier = Modifier.size(28.dp))
                        Text(
                            text = "BHARAT OS 1.0",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = onReplayBoot) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = "Restart Boot Experience",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = { Text("Search 21 built-in apps...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("start_menu_search_input")
                    )

                    // Category chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${BharatAppId.entries.size})") }
                        )
                        AppCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val filteredApps = remember(filterQuery, selectedCategory) {
                        BharatAppId.entries.filter { app ->
                            val matchesCat = selectedCategory == null || app.category == selectedCategory
                            val matchesQuery = filterQuery.isBlank() ||
                                app.title.contains(filterQuery, ignoreCase = true) ||
                                app.subtitle.contains(filterQuery, ignoreCase = true)
                            matchesCat && matchesQuery
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 104.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredApps, key = { it.name }) { app ->
                            val isPinned = app in pinnedApps
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .clickable { onOpenApp(app, null) }
                                    .testTag("start_app_${app.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(app.accentColor.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = app.icon,
                                                contentDescription = app.title,
                                                tint = app.accentColor,
                                                modifier = Modifier.size(23.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = if (isPinned) "Unpin" else "Pin",
                                            tint = if (isPinned) glass.accentPrimary else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(14.dp)
                                                .clickable { onTogglePin(app) }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = app.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (recentApps.isNotEmpty() || recentFiles.isNotEmpty()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            recentApps.take(4).forEach { app ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.clickable { onOpenApp(app, null) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(app.icon, null, tint = app.accentColor, modifier = Modifier.size(14.dp))
                                        Text(app.title, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopSearchOverlay(
    visible: Boolean,
    query: String,
    notes: List<NoteEntity>,
    bookmarks: List<BookmarkEntity>,
    recentFiles: List<RecentFileEntity>,
    onQueryChange: (String) -> Unit,
    onOpenApp: (BharatAppId, WindowLaunchPayload?) -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalBharatGlass.current
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                modifier = Modifier
                    .padding(top = 48.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(20.dp))
                    .clickable(enabled = false, onClick = {}),
                shape = RoundedCornerShape(20.dp),
                color = glass.glassSurfaceStrong
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Search apps, notes, bookmarks, recent files...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        trailingIcon = {
                            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close Search") }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val matchingApps = BharatAppId.entries.filter {
                        query.isBlank() || it.title.contains(query, true) || it.subtitle.contains(query, true)
                    }.take(6)
                    val matchingNotes = notes.filter {
                        query.isNotBlank() && (it.title.contains(query, true) || it.content.contains(query, true))
                    }.take(4)
                    val matchingBookmarks = bookmarks.filter {
                        query.isNotBlank() && (it.title.contains(query, true) || it.url.contains(query, true))
                    }.take(4)
                    val matchingFiles = recentFiles.filter {
                        query.isNotBlank() && it.displayName.contains(query, true)
                    }.take(4)

                    LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matchingApps) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenApp(app, null) }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(app.icon, null, tint = app.accentColor, modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.title, style = MaterialTheme.typography.titleSmall)
                                    Text(app.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("App", style = MaterialTheme.typography.labelSmall, color = glass.accentPrimary)
                            }
                        }
                        items(matchingNotes) { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenApp(BharatAppId.NOTES, null) }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(BharatAppId.NOTES.icon, null, tint = BharatAppId.NOTES.accentColor)
                                Spacer(Modifier.width(10.dp))
                                Text(note.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("Note", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        items(matchingBookmarks) { bm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenApp(BharatAppId.BROWSER, WindowLaunchPayload(url = bm.url)) }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(BharatAppId.BROWSER.icon, null, tint = BharatAppId.BROWSER.accentColor)
                                Spacer(Modifier.width(10.dp))
                                Text(bm.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("Bookmark", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        items(matchingFiles) { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val app = runCatching { BharatAppId.valueOf(file.sourceAppId) }.getOrDefault(BharatAppId.FILE_EXPLORER)
                                        onOpenApp(app, WindowLaunchPayload(filePath = file.pathOrUri, titleOverride = file.displayName))
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(BharatAppId.FILE_EXPLORER.icon, null, tint = BharatAppId.FILE_EXPLORER.accentColor)
                                Spacer(Modifier.width(10.dp))
                                Text(file.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("Recent File", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickSettingsOverlay(
    visible: Boolean,
    settings: OsSettings,
    battery: BatterySnapshot,
    network: NetworkSnapshot,
    volumePercent: Int,
    onVolumeChange: (Int) -> Unit,
    onUpdateSettings: ((OsSettings) -> OsSettings) -> Unit,
    onOpenSettingsApp: () -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalBharatGlass.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClose),
            contentAlignment = Alignment.BottomEnd
        ) {
            Surface(
                modifier = Modifier
                    .padding(12.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(20.dp))
                    .clickable(enabled = false, onClick = {})
                    .testTag("quick_settings_panel"),
                shape = RoundedCornerShape(20.dp),
                color = glass.glassSurfaceStrong
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quick Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = onOpenSettingsApp) {
                            Icon(Icons.Rounded.Settings, "All Settings")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickToggleTile(
                            title = when (settings.themeMode) {
                                OsThemeMode.DARK -> "Dark Mode"
                                OsThemeMode.LIGHT -> "Light Mode"
                                OsThemeMode.SYSTEM -> "System"
                                OsThemeMode.BATTERY_AWARE -> "Battery Theme"
                            },
                            icon = if (settings.themeMode == OsThemeMode.LIGHT) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            active = settings.themeMode != OsThemeMode.LIGHT,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val next = when (settings.themeMode) {
                                    OsThemeMode.DARK -> OsThemeMode.LIGHT
                                    OsThemeMode.LIGHT -> OsThemeMode.BATTERY_AWARE
                                    OsThemeMode.BATTERY_AWARE -> OsThemeMode.SYSTEM
                                    OsThemeMode.SYSTEM -> OsThemeMode.DARK
                                }
                                onUpdateSettings { it.copy(themeMode = next) }
                            }
                        )
                        QuickToggleTile(
                            title = if (settings.landscapeDesktopMode) "Landscape OS" else "Auto Rotate",
                            icon = Icons.Rounded.ScreenRotation,
                            active = settings.landscapeDesktopMode,
                            modifier = Modifier.weight(1f),
                            onClick = { onUpdateSettings { it.copy(landscapeDesktopMode = !it.landscapeDesktopMode) } }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickToggleTile(
                            title = if (settings.immersiveFullscreen) "Immersive On" else "Standard Bars",
                            icon = Icons.Rounded.Fullscreen,
                            active = settings.immersiveFullscreen,
                            modifier = Modifier.weight(1f),
                            onClick = { onUpdateSettings { it.copy(immersiveFullscreen = !it.immersiveFullscreen) } }
                        )
                        QuickToggleTile(
                            title = if (settings.animationsEnabled) "Animations On" else "Reduced Motion",
                            icon = Icons.Rounded.Brightness4,
                            active = settings.animationsEnabled,
                            modifier = Modifier.weight(1f),
                            onClick = { onUpdateSettings { it.copy(animationsEnabled = !it.animationsEnabled) } }
                        )
                    }

                    // Accent Quick Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Accent", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OsAccentPreset.entries.forEach { preset ->
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(preset.primary)
                                        .border(
                                            width = if (settings.accentPreset == preset) 2.5.dp else 0.dp,
                                            color = Color.White,
                                            shape = CircleShape
                                        )
                                        .clickable { onUpdateSettings { it.copy(accentPreset = preset) } }
                                )
                            }
                        }
                    }

                    // Volume Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("System Audio Volume", style = MaterialTheme.typography.labelMedium)
                            Text("$volumePercent%", style = MaterialTheme.typography.labelSmall)
                        }
                        Slider(
                            value = volumePercent.toFloat(),
                            onValueChange = { onVolumeChange(it.toInt()) },
                            valueRange = 0f..100f
                        )
                    }

                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${network.transportLabel} • ${if (network.isMetered) "Metered" else "Unmetered"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Battery ${battery.levelPercent}% (${battery.chargeSource})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToggleTile(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalBharatGlass.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) glass.accentPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
            .height(54.dp)
            .border(
                width = 1.dp,
                color = if (active) glass.accentPrimary.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (active) glass.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NotificationCentreOverlay(
    visible: Boolean,
    notifications: List<OsNotification>,
    onClearAll: () -> Unit,
    onOpenSourceApp: (BharatAppId) -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalBharatGlass.current
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 3 },
        exit = fadeOut() + slideOutVertically { it / 3 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClose),
            contentAlignment = Alignment.BottomEnd
        ) {
            Surface(
                modifier = Modifier
                    .padding(12.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .height(420.dp)
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(20.dp))
                    .clickable(enabled = false, onClick = {}),
                shape = RoundedCornerShape(20.dp),
                color = glass.glassSurfaceStrong
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Notification Centre", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onClearAll, enabled = notifications.isNotEmpty()) {
                            Icon(Icons.Rounded.ClearAll, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (notifications.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "No new notifications",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(notifications, key = { it.id }) { notif ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = notif.sourceApp != null) {
                                            notif.sourceApp?.let { onOpenSourceApp(it) }
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                notif.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                timeFmt.format(Date(notif.timestampMs)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            notif.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AltTabSwitcherOverlay(
    visible: Boolean,
    windows: List<DesktopWindow>,
    selectedIndex: Int,
    onSelectWindow: (DesktopWindow) -> Unit,
    onDismiss: () -> Unit
) {
    val ordered = remember(windows) { windows.sortedByDescending { it.zIndex } }
    val glass = LocalBharatGlass.current

    AnimatedVisibility(visible = visible && ordered.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = glass.glassSurfaceStrong,
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 600.dp)
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.DesktopWindows, null, tint = glass.accentPrimary)
                        Text("Switch Window (Alt+Tab)", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ordered.forEachIndexed { idx, win ->
                            val selected = idx == selectedIndex.coerceIn(0, (ordered.size - 1).coerceAtLeast(0))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) glass.accentPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .width(120.dp)
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = if (selected) glass.accentPrimary else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectWindow(win) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(win.appId.icon, null, tint = win.appId.accentColor, modifier = Modifier.size(30.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(win.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
