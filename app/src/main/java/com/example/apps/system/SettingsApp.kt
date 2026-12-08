package com.example.apps.system

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.BharatAppId
import com.example.core.model.DesktopLayoutMode
import com.example.core.model.NotificationCategory
import com.example.core.model.OsAccentPreset
import com.example.core.model.OsThemeMode
import com.example.core.model.TaskbarAlignment
import com.example.core.model.WallpaperPreset
import com.example.core.system.SoundEffectsManager
import com.example.ui.components.BharatLogo
import com.example.ui.desktop.OsViewModel
import kotlinx.coroutines.launch
import java.io.File

private enum class SettingsCategory(val label: String, val icon: ImageVector) {
    PERSONALIZATION("Personalization", Icons.Rounded.Palette),
    DISPLAY("Display", Icons.Rounded.DisplaySettings),
    SOUND("Sound", Icons.AutoMirrored.Rounded.VolumeUp),
    PRIVACY("Privacy", Icons.Rounded.PrivacyTip),
    STORAGE("Storage", Icons.Rounded.Storage),
    ABOUT("About", Icons.Rounded.Info)
}

@Composable
fun SettingsApp(osViewModel: OsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by osViewModel.settings.collectAsStateWithLifecycle()
    val uiState by osViewModel.uiState.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(SettingsCategory.PERSONALIZATION) }
    var storageRefresh by remember { mutableIntStateOf(0) }
    var showLicensesDialog by remember { mutableStateOf(false) }

    val filesBytes = remember(storageRefresh) { osViewModel.telemetry.folderSizeBytes(context.filesDir) }
    val cacheBytes = remember(storageRefresh) { osViewModel.telemetry.folderSizeBytes(context.cacheDir) }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left Sidebar Categories
        Column(
            modifier = Modifier
                .width(178.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Bharat Settings",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            SettingsCategory.entries.forEach { cat ->
                val selected = cat == selectedCategory
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedCategory = cat }
                        .testTag("settings_cat_${cat.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            cat.icon,
                            contentDescription = cat.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(cat.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Right Content Pane
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedCategory) {
                SettingsCategory.PERSONALIZATION -> {
                    item {
                        Text("Theme Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OsThemeMode.entries.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { mode ->
                                        FilterChip(
                                            selected = settings.themeMode == mode,
                                            onClick = { osViewModel.updateSettings { it.copy(themeMode = mode) } },
                                            label = { Text(mode.label) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Accent Colour", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OsAccentPreset.entries.forEach { preset ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(preset.primary)
                                            .border(if (settings.accentPreset == preset) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            .clickable { osViewModel.updateSettings { it.copy(accentPreset = preset) } }
                                    )
                                    Text(preset.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    item {
                        Text("Desktop Wallpaper", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            WallpaperPreset.entries.forEach { wp ->
                                FilterChip(
                                    selected = settings.wallpaper == wp,
                                    onClick = { osViewModel.updateSettings { it.copy(wallpaper = wp) } },
                                    label = { Text(wp.label) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    item {
                        Text("Taskbar & Icons", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TaskbarAlignment.entries.forEach { align ->
                                FilterChip(
                                    selected = settings.taskbarAlignment == align,
                                    onClick = { osViewModel.updateSettings { it.copy(taskbarAlignment = align) } },
                                    label = { Text(align.label) }
                                )
                            }
                        }
                        SettingSwitchRow("Compact Taskbar", settings.taskbarCompact) { v ->
                            osViewModel.updateSettings { it.copy(taskbarCompact = v) }
                        }
                        SettingSwitchRow("Window & Desktop Animations", settings.animationsEnabled) { v ->
                            osViewModel.updateSettings { it.copy(animationsEnabled = v) }
                        }
                        SettingSwitchRow("Show Boot Animation on Startup", settings.bootAnimationEnabled) { v ->
                            osViewModel.updateSettings { it.copy(bootAnimationEnabled = v) }
                        }
                        SettingSwitchRow("Auto-Enter Desktop After Boot", settings.autoEnterDesktopAfterBoot) { v ->
                            osViewModel.updateSettings { it.copy(autoEnterDesktopAfterBoot = v) }
                        }
                    }

                    item {
                        Text("Desktop Icon Size (${(settings.iconSizeScale * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = settings.iconSizeScale,
                            onValueChange = { osViewModel.updateSettings { s -> s.copy(iconSizeScale = it) } },
                            valueRange = 0.8f..1.35f
                        )
                        Text("System Font Scale (${(settings.fontScale * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = settings.fontScale,
                            onValueChange = { osViewModel.updateSettings { s -> s.copy(fontScale = it) } },
                            valueRange = 0.85f..1.25f
                        )
                    }
                }

                SettingsCategory.DISPLAY -> {
                    item {
                        Text("Display & Workspace", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        SettingSwitchRow("Landscape Desktop Mode", settings.landscapeDesktopMode) { v ->
                            osViewModel.updateSettings { it.copy(landscapeDesktopMode = v) }
                        }
                        SettingSwitchRow("Immersive Full-Screen System Bars", settings.immersiveFullscreen) { v ->
                            osViewModel.updateSettings { it.copy(immersiveFullscreen = v) }
                        }
                    }
                    item {
                        Text("Desktop Layout Preset", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DesktopLayoutMode.entries.forEach { layout ->
                                FilterChip(
                                    selected = settings.desktopLayout == layout,
                                    onClick = { osViewModel.updateSettings { it.copy(desktopLayout = layout) } },
                                    label = { Text(layout.label) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            osViewModel.resetDesktopIconPositions()
                            osViewModel.addNotification("Desktop Layout", "Desktop icon positions reset.", BharatAppId.SETTINGS, NotificationCategory.SYSTEM)
                        }) { Text("Reset Desktop Icon Grid") }
                    }
                }

                SettingsCategory.SOUND -> {
                    item {
                        Text("Sound & Audio Preferences", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        SettingSwitchRow("Startup Chime", settings.startupSoundEnabled) { v ->
                            osViewModel.updateSettings { it.copy(startupSoundEnabled = v) }
                        }
                        SettingSwitchRow("Notification Sound", settings.notificationSoundEnabled) { v ->
                            osViewModel.updateSettings { it.copy(notificationSoundEnabled = v) }
                        }
                        SettingSwitchRow("Application Tap Feedback", settings.appSoundsEnabled) { v ->
                            osViewModel.updateSettings { it.copy(appSoundsEnabled = v) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Device Media Volume (${uiState.volumePercent}%)", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = uiState.volumePercent.toFloat(),
                            onValueChange = { osViewModel.setVolumePercent(it.toInt()) },
                            valueRange = 0f..100f
                        )
                        Button(onClick = { SoundEffectsManager.playStartupChime(true) }) {
                            Text("Preview Bharat OS Startup Chime")
                        }
                    }
                }

                SettingsCategory.PRIVACY -> {
                    item {
                        Text("Privacy & Local Data Controls", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                scope.launch { osViewModel.repository.clearHistory() }
                                osViewModel.addNotification("Privacy", "Browser history cleared.", BharatAppId.SETTINGS, NotificationCategory.SECURITY)
                            }) { Text("Clear Browser History") }
                            OutlinedButton(onClick = {
                                scope.launch { osViewModel.repository.clearRecentFiles() }
                                osViewModel.addNotification("Privacy", "Recent files list cleared.", BharatAppId.SETTINGS, NotificationCategory.SECURITY)
                            }) { Text("Clear Recent Files") }
                        }
                    }
                    item {
                        HorizontalDivider()
                        Text("Runtime Android Permissions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val locGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        } else true
                        PermissionRow("Internet & Network State", "Granted (Normal)", true)
                        PermissionRow("Coarse Location (Weather)", if (locGranted) "Granted" else "Not Granted", locGranted)
                        PermissionRow("Notifications", if (notifGranted) "Granted" else "Not Granted", notifGranted)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }) {
                            Text("Manage in Android System Settings")
                        }
                    }
                }

                SettingsCategory.STORAGE -> {
                    item {
                        Text("Bharat OS Storage & Cache", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("BharatHome & App Data: ${formatBytes(filesBytes)}", style = MaterialTheme.typography.bodyMedium)
                                Text("Temporary Cache: ${formatBytes(cacheBytes)}", style = MaterialTheme.typography.bodyMedium)
                                Text("External Access: Android Storage Access Framework (SAF)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val freed = osViewModel.telemetry.clearAppCache()
                                storageRefresh++
                                osViewModel.addNotification("Storage Cleaned", "Freed ${formatBytes(freed)} of cache.", BharatAppId.SETTINGS, NotificationCategory.SYSTEM)
                            }) { Text("Clear App Cache") }
                            OutlinedButton(onClick = { osViewModel.openApp(BharatAppId.FILE_EXPLORER) }) {
                                Text("Open File Explorer")
                            }
                        }
                    }
                }

                SettingsCategory.ABOUT -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BharatLogo(modifier = Modifier.size(56.dp))
                            Column {
                                Text("BHARAT OS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Version 1.0 • Build BOS-1.0.2026", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Environment: Native Kotlin + Jetpack Compose Desktop", style = MaterialTheme.typography.bodyMedium)
                                Text("Android Host: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.bodySmall)
                                Text("Hardware: ${Build.MANUFACTURER} ${Build.MODEL}", style = MaterialTheme.typography.bodySmall)
                                Text("Architecture: ${Build.SUPPORTED_ABIS.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { showLicensesDialog = true }) {
                            Text("Open-Source Licenses")
                        }
                    }
                }
            }
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open-Source Licenses") },
            text = {
                Text(
                    "BHARAT OS 1.0 uses open-source libraries under Apache-2.0 / BSD licenses:\n" +
                        "• AndroidX Jetpack Compose, Material 3, Room, DataStore\n" +
                        "• Kotlin & Kotlinx Coroutines\n" +
                        "• OkHttp & Coil\n" +
                        "• JSch (mwiede fork) for SSH-2\n" +
                        "• Plus Jakarta Sans, Outfit & JetBrains Mono fonts"
                )
            },
            confirmButton = { TextButton(onClick = { showLicensesDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(name: String, status: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(name, style = MaterialTheme.typography.bodyMedium)
        Text(
            status,
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) Color(0xFF10B981) else Color(0xFFF59E0B)
        )
    }
}
