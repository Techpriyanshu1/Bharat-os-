package com.example.apps.system

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.BharatAppId
import com.example.core.system.InstalledAndroidApp
import com.example.core.system.SystemTelemetrySnapshot
import com.example.ui.desktop.OsViewModel
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun SystemMonitorApp(osViewModel: OsViewModel) {
    val uiState by osViewModel.uiState.collectAsStateWithLifecycle()
    var snapshot by remember { mutableStateOf<SystemTelemetrySnapshot?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            snapshot = withContext(Dispatchers.IO) {
                osViewModel.telemetry.readFullSnapshot(uiState.battery)
            }
            delay(2000L)
        }
    }

    val s = snapshot
    if (s == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Reading Android telemetry...")
        }
        return
    }

    val ramUsed = (s.totalRamBytes - s.availableRamBytes).coerceAtLeast(0L)
    val ramProgress = if (s.totalRamBytes > 0) ramUsed.toFloat() / s.totalRamBytes.toFloat() else 0f
    val storageUsed = (s.storageTotalBytes - s.storageAvailableBytes).coerceAtLeast(0L)
    val storageProgress = if (s.storageTotalBytes > 0) storageUsed.toFloat() / s.storageTotalBytes.toFloat() else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
            .testTag("system_monitor_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("System Telemetry (Live Public Android APIs)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        item {
            TelemetryCard("Device & Kernel") {
                TelemetryRow("Device", s.deviceModel)
                TelemetryRow("OS", s.androidVersion)
                TelemetryRow("Kernel", s.kernelVersion)
                TelemetryRow("CPU Hardware", "${s.cpuHardwareModel} (${s.cpuCores} logical cores)")
                TelemetryRow("ABIs", s.supportedAbis)
            }
        }

        item {
            TelemetryCard("Memory (ActivityManager & Runtime)") {
                TelemetryRow("System RAM Used", "${formatBytes(ramUsed)} / ${formatBytes(s.totalRamBytes)}")
                LinearProgressIndicator(progress = { ramProgress }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                TelemetryRow("Low Memory Flag", if (s.isLowMemory) "YES" else "Normal")
                TelemetryRow("Bharat OS JVM Heap", "${formatBytes(s.appHeapUsedBytes)} / ${formatBytes(s.appHeapMaxBytes)}")
                TelemetryRow("App Total PSS", "${s.appNativePssKb / 1024} MB (${s.appNativePssKb} KB)")
            }
        }

        item {
            TelemetryCard("Storage (StatFs)") {
                TelemetryRow("Internal Storage Used", "${formatBytes(storageUsed)} / ${formatBytes(s.storageTotalBytes)}")
                LinearProgressIndicator(progress = { storageProgress }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                TelemetryRow("Available Free", formatBytes(s.storageAvailableBytes))
                TelemetryRow("Bharat OS App Data", formatBytes(s.appFilesSizeBytes))
                TelemetryRow("Bharat OS Cache", formatBytes(s.appCacheSizeBytes))
            }
        }

        item {
            TelemetryCard("Battery & Network") {
                TelemetryRow("Battery Level", "${s.battery.levelPercent}% (${s.battery.chargeSource})")
                TelemetryRow("Health / Temp / Volt", "${s.battery.healthLabel} • ${s.battery.temperatureC}°C • ${s.battery.voltageMv} mV")
                TelemetryRow("Network Transport", "${s.network.transportLabel} (${if (s.network.isMetered) "Metered" else "Unmetered"})")
                TelemetryRow("Link Bandwidth Cap", "↓ ${s.network.downstreamKbps} kbps / ↑ ${s.network.upstreamKbps} kbps")
            }
        }

        item {
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0x1AF59E0B), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Warning, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                    Column {
                        Text("Android API Boundary Notice", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            s.cpuGovernorOrRestrictedNote + ". BHARAT OS never invents synthetic CPU/thermal curves when restricted.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            TelemetryCard("Visible App Processes (${s.runningProcessesCount})") {
                s.runningProcessSummaries.forEach { proc ->
                    Text(proc, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun TelemetryCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
internal fun TelemetryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun TaskInfoApp(osViewModel: OsViewModel) {
    val uiState by osViewModel.uiState.collectAsStateWithLifecycle()
    var procSnapshot by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        procSnapshot = withContext(Dispatchers.IO) {
            osViewModel.telemetry.readFullSnapshot(uiState.battery).runningProcessSummaries
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Active Desktop Windows (${uiState.windows.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { osViewModel.minimizeAllWindows() }) { Text("Minimize All") }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.windows, key = { it.instanceId }) { win ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(win.appId.icon, null, tint = win.appId.accentColor, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(win.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Workspace D${win.workspaceIndex + 1} • ${if (win.isMinimized) "Minimized" else win.snapMode.name} • z=${win.zIndex}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { osViewModel.focusWindow(win.instanceId) }) {
                            Icon(Icons.Rounded.Launch, "Focus")
                        }
                        IconButton(onClick = { osViewModel.minimizeWindow(win.instanceId) }) {
                            Icon(Icons.Rounded.Minimize, "Minimize")
                        }
                        IconButton(onClick = { osViewModel.closeWindow(win.instanceId) }) {
                            Icon(Icons.Rounded.Close, "End Task", tint = Color(0xFFEF4444))
                        }
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text("Android OS Process Visibility (${procSnapshot.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(procSnapshot) { proc ->
                Text(proc, fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun AppManagerApp(osViewModel: OsViewModel) {
    var androidApps by remember { mutableStateOf<List<InstalledAndroidApp>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var showSystemApps by remember { mutableStateOf(false) }
    var showInternalTab by remember { mutableStateOf(false) }

    suspend fun reload() {
        androidApps = withContext(Dispatchers.IO) { osViewModel.appLauncher.loadInstalledApps() }
    }

    LaunchedEffect(Unit) { reload() }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = !showInternalTab, onClick = { showInternalTab = false }, label = { Text("Android Apps (${androidApps.size})") })
            FilterChip(selected = showInternalTab, onClick = { showInternalTab = true }, label = { Text("Bharat OS (${BharatAppId.entries.size})") })
            if (!showInternalTab) {
                FilterChip(selected = showSystemApps, onClick = { showSystemApps = !showSystemApps }, label = { Text("Include System") })
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Filter applications...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (showInternalTab) {
            val filtered = BharatAppId.entries.filter {
                search.isBlank() || it.title.contains(search, true) || it.category.label.contains(search, true)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.name }) { app ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(app.icon, null, tint = app.accentColor, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.title, style = MaterialTheme.typography.titleSmall)
                                Text("${app.category.label} • ${app.subtitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { osViewModel.openApp(app) }) { Text("Open") }
                        }
                    }
                }
            }
        } else {
            val filtered = androidApps.filter {
                (showSystemApps || !it.isSystemApp) &&
                    (search.isBlank() || it.label.contains(search, true) || it.packageName.contains(search, true))
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.packageName }) { app ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            val bmp = remember(app.packageName) { runCatching { app.icon?.toBitmap(64, 64)?.asImageBitmap() }.getOrNull() }
                            if (bmp != null) {
                                Image(bitmap = bmp, contentDescription = app.label, modifier = Modifier.size(32.dp))
                            } else {
                                Icon(Icons.Rounded.Apps, null, modifier = Modifier.size(32.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${app.packageName} • v${app.versionName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { osViewModel.appLauncher.launchApp(app.packageName) }) {
                                Icon(Icons.Rounded.Launch, "Launch")
                            }
                            IconButton(onClick = { osViewModel.appLauncher.openAppSettings(app.packageName) }) {
                                Icon(Icons.Rounded.Info, "App Info")
                            }
                            if (!app.isSystemApp) {
                                IconButton(onClick = { osViewModel.appLauncher.requestUninstall(app.packageName) }) {
                                    Icon(Icons.Rounded.Delete, "Uninstall", tint = Color(0xFFEF4444))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
