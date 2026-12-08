package com.example.apps.system

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.StoreAppEntity
import com.example.core.model.BharatAppId
import com.example.core.model.NotificationCategory
import com.example.core.model.WindowLaunchPayload
import com.example.core.system.ApkInspectionResult
import com.example.ui.desktop.OsViewModel
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AppStoreApp(osViewModel: OsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storeApps by osViewModel.storeApps.collectAsStateWithLifecycle()

    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var installedOnly by remember { mutableStateOf(false) }
    var detailApp by remember { mutableStateOf<StoreAppEntity?>(null) }
    var apkInspection by remember { mutableStateOf<ApkInspectionResult?>(null) }
    var apkError by remember { mutableStateOf<String?>(null) }

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val tmp = File(context.cacheDir, "inspect_${System.currentTimeMillis()}.apk")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            tmp.outputStream().use { out -> input.copyTo(out) }
                        }
                        val info = osViewModel.appLauncher.inspectLocalApk(tmp.absolutePath)
                        tmp.delete()
                        info
                    }
                }
                res.onSuccess { info ->
                    if (info != null) {
                        apkInspection = info
                        apkError = null
                    } else {
                        apkError = "Selected file is not a valid Android APK package."
                    }
                }.onFailure {
                    apkError = "Could not inspect APK: ${it.message}"
                }
            }
        }
    }

    val categories = remember(storeApps) {
        listOf("All") + storeApps.map { it.category }.distinct()
    }

    val filtered = remember(storeApps, search, selectedCategory, installedOnly) {
        storeApps.filter { app ->
            (!installedOnly || app.isInstalled) &&
                (selectedCategory == "All" || app.category == selectedCategory) &&
                (search.isBlank() || app.name.contains(search, true) || app.description.contains(search, true))
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ShoppingBag, null, tint = Color(0xFFFF9933))
                Text("Bharat Store", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) }) {
                Icon(Icons.Rounded.Android, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Inspect APK")
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search apps & web workspaces...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = installedOnly, onClick = { installedOnly = !installedOnly }, label = { Text("Installed") })
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) }
                )
            }
        }

        apkError?.let {
            Text(it, color = Color(0xFFEF4444), style = MaterialTheme.typography.labelMedium)
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.packageId }) { app ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth().clickable { detailApp = app }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(app.accentHex).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ShoppingBag, null, tint = Color(app.accentHex))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${app.category} • v${app.version}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(app.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        if (app.isInstalled) {
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(onClick = {
                                    osViewModel.openApp(
                                        BharatAppId.BROWSER,
                                        WindowLaunchPayload(url = app.launchUrl, titleOverride = app.name),
                                        forceNewInstance = true
                                    )
                                }) { Text("Open") }
                                TextButton(onClick = {
                                    scope.launch { osViewModel.repository.setStoreAppInstalled(app.packageId, false) }
                                }) { Text("Remove", color = Color(0xFFEF4444)) }
                            }
                        } else {
                            Button(onClick = {
                                scope.launch { osViewModel.repository.setStoreAppInstalled(app.packageId, true) }
                                osViewModel.addNotification("App Installed", "${app.name} added to Bharat OS.", BharatAppId.APP_STORE, NotificationCategory.APP)
                            }) { Text("Install") }
                        }
                    }
                }
            }
        }
    }

    detailApp?.let { app ->
        AlertDialog(
            onDismissRequest = { detailApp = null },
            title = { Text(app.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Package ID: ${app.packageId}", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall)
                    Text("Category: ${app.category} • Version ${app.version}")
                    Text(app.description)
                    Text("Status: ${if (app.isInstalled) "Installed in Bharat OS" else "Available"}")
                }
            },
            confirmButton = {
                Button(onClick = {
                    osViewModel.appLauncher.openExternalUrl(app.externalStoreUrl)
                    detailApp = null
                }) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Official Store Page")
                }
            },
            dismissButton = { TextButton(onClick = { detailApp = null }) { Text("Close") } }
        )
    }

    apkInspection?.let { info ->
        AlertDialog(
            onDismissRequest = { apkInspection = null },
            title = { Text("APK Package Inspector") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("App Label: ${info.appLabel}", fontWeight = FontWeight.Bold)
                    Text("Package: ${info.packageName}", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall)
                    Text("Version: ${info.versionName}")
                    HorizontalDivider()
                    Text(
                        "Direct third-party APK sideloading requires Android 'Install unknown apps' authorization (${if (info.canRequestPackageInstalls) "Allowed" else "Disabled"}). For Play-compliant security, install external apps via official Play Store / F-Droid links.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = { TextButton(onClick = { apkInspection = null }) { Text("Close") } }
        )
    }
}

// =====================================================================
// WINDOWS EXE COMPATIBILITY CENTER (MODULAR ARCHITECTURE + REAL PE PARSER)
// =====================================================================

interface WindowsCompatibilityRuntime {
    val runtimeName: String
    fun probeAvailability(): RuntimeProbeStatus
}

data class RuntimeProbeStatus(
    val isAvailable: Boolean,
    val details: String
)

class ExternalCompatibilityRuntimeProbe(private val context: android.content.Context) : WindowsCompatibilityRuntime {
    override val runtimeName: String = "External Wine / Box64 / Winlator Bridge"
    override fun probeAvailability(): RuntimeProbeStatus {
        val candidatePackages = listOf("com.winlator", "org.winehq.wine", "com.termux.x11")
        val pm = context.packageManager
        val found = candidatePackages.firstOrNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }
        return if (found != null) {
            RuntimeProbeStatus(
                isAvailable = true,
                details = "Detected external runtime package ($found). Direct cross-app execution still requires user export to that runtime."
            )
        } else {
            RuntimeProbeStatus(
                isAvailable = false,
                details = "No Wine, Box64, or Windows translation runtime is installed on this Android device."
            )
        }
    }
}

data class PeInspectionReport(
    val fileName: String,
    val fileSizeBytes: Long,
    val sha256: String,
    val isValidMzHeader: Boolean,
    val isValidPeSignature: Boolean,
    val machineArch: String,
    val subsystem: String,
    val sectionsCount: Int,
    val compileTimestampUtc: String,
    val compatibilityVerdict: String
)

@Composable
fun ExeCompatibilityApp(
    osViewModel: OsViewModel,
    payload: WindowLaunchPayload?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val runtimeProbe = remember { ExternalCompatibilityRuntimeProbe(context) }
    val runtimeStatus = remember { runtimeProbe.probeAvailability() }

    var report by remember { mutableStateOf<PeInspectionReport?>(null) }
    var parseError by remember { mutableStateOf<String?>(null) }

    fun inspectStream(fileName: String, sizeHint: Long, openStream: () -> InputStream?) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    openStream()?.use { stream -> parsePeHeader(fileName, sizeHint, stream) }
                        ?: throw IllegalStateException("Cannot read file stream")
                }
            }
            res.onSuccess {
                report = it
                parseError = null
            }.onFailure {
                parseError = "Failed to inspect binary: ${it.message}"
            }
        }
    }

    LaunchedEffect(payload) {
        payload?.filePath?.let { path ->
            val f = File(path)
            if (f.exists()) inspectStream(f.name, f.length()) { f.inputStream() }
        }
        payload?.contentUri?.let { uriStr ->
            val u = Uri.parse(uriStr)
            inspectStream(payload.titleOverride ?: (u.lastPathSegment ?: "program.exe"), 0L) {
                context.contentResolver.openInputStream(u)
            }
        }
    }

    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment ?: "selected.exe"
            osViewModel.recordRecentFile(uri.toString(), name, BharatAppId.EXE_COMPATIBILITY, "exe")
            inspectStream(name, 0L) { context.contentResolver.openInputStream(uri) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
            .testTag("exe_compatibility_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Memory, null, tint = Color(0xFF7C3AED))
                    Text("Windows EXE Compatibility Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { exePicker.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Select .EXE")
                }
            }
        }

        // Runtime Availability Check Card
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (runtimeStatus.isAvailable) Color(0x1A10B981) else Color(0x1AF59E0B),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = if (runtimeStatus.isAvailable) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (runtimeStatus.isAvailable) Color(0xFF10B981) else Color(0xFFF59E0B)
                    )
                    Column {
                        Text("Runtime Status: ${runtimeProbe.runtimeName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(runtimeStatus.details, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Honest Unsupported Explanation
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Why Android Cannot Natively Run .EXE Files", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Windows executables (.exe) use the Microsoft PE/COFF binary format, Win32 APIs, and typically x86/x86_64 instructions. Android uses ELF binaries on ARM64 with the Bionic/ART runtime. Execution requires a genuine compatibility layer (such as Wine + Box64) configured externally; BHARAT OS inspects headers accurately and never simulates fake execution.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        parseError?.let { err ->
            item { Text(err, color = Color(0xFFEF4444), style = MaterialTheme.typography.bodySmall) }
        }

        report?.let { r ->
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PE Binary Inspection: ${r.fileName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        HorizontalDivider()
                        TelemetryRow("DOS MZ Header", if (r.isValidMzHeader) "Valid (0x4D5A)" else "Missing")
                        TelemetryRow("PE Signature", if (r.isValidPeSignature) "Valid (PE\\0\\0)" else "Not a PE Executable")
                        TelemetryRow("Target Architecture", r.machineArch)
                        TelemetryRow("Subsystem", r.subsystem)
                        TelemetryRow("COFF Sections", "${r.sectionsCount}")
                        TelemetryRow("Compiled (UTC)", r.compileTimestampUtc)
                        TelemetryRow("File Size", formatBytes(r.fileSizeBytes))
                        Text("SHA-256: ${r.sha256}", fontFamily = JetBrainsMono, style = MaterialTheme.typography.labelSmall)
                        HorizontalDivider()
                        Text("Compatibility Verdict: ${r.compatibilityVerdict}", style = MaterialTheme.typography.labelLarge, color = Color(0xFFF59E0B))
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(onClick = {
                            val summary = buildString {
                                appendLine("BHARAT OS EXE Compatibility Report")
                                appendLine("File: ${r.fileName}")
                                appendLine("Architecture: ${r.machineArch}")
                                appendLine("Subsystem: ${r.subsystem}")
                                appendLine("SHA-256: ${r.sha256}")
                                appendLine("Verdict: ${r.compatibilityVerdict}")
                            }
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "EXE Inspection: ${r.fileName}")
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(share, "Share Inspection Report"))
                        }) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share / Export Report")
                        }
                    }
                }
            }
        }
    }
}

internal fun parsePeHeader(fileName: String, sizeHint: Long, stream: InputStream): PeInspectionReport {
    val bytes = stream.readBytes()
    val actualSize = if (bytes.isNotEmpty()) bytes.size.toLong() else sizeHint
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    val shaHex = digest.joinToString("") { "%02x".format(it) }

    val hasMz = bytes.size >= 64 && bytes[0] == 0x4D.toByte() && bytes[1] == 0x5A.toByte()
    if (!hasMz) {
        return PeInspectionReport(
            fileName = fileName,
            fileSizeBytes = actualSize,
            sha256 = shaHex,
            isValidMzHeader = false,
            isValidPeSignature = false,
            machineArch = "Unknown",
            subsystem = "Unknown",
            sectionsCount = 0,
            compileTimestampUtc = "N/A",
            compatibilityVerdict = "Not a valid Windows MZ/PE binary."
        )
    }

    val peOffset = u32le(bytes, 0x3C)
    val hasPe = peOffset >= 0 && peOffset + 24 < bytes.size &&
        bytes[peOffset] == 0x50.toByte() && bytes[peOffset + 1] == 0x45.toByte() &&
        bytes[peOffset + 2] == 0x00.toByte() && bytes[peOffset + 3] == 0x00.toByte()

    if (!hasPe) {
        return PeInspectionReport(
            fileName = fileName,
            fileSizeBytes = actualSize,
            sha256 = shaHex,
            isValidMzHeader = true,
            isValidPeSignature = false,
            machineArch = "Legacy DOS / Non-PE",
            subsystem = "DOS",
            sectionsCount = 0,
            compileTimestampUtc = "N/A",
            compatibilityVerdict = "Legacy DOS MZ executable without PE header; unsupported natively."
        )
    }

    val coffStart = peOffset + 4
    val machine = u16le(bytes, coffStart)
    val sections = u16le(bytes, coffStart + 2)
    val timestamp = u32le(bytes, coffStart + 4).toLong() and 0xFFFFFFFFL
    val optHeaderStart = coffStart + 20
    val subsystemCode = if (optHeaderStart + 70 < bytes.size) u16le(bytes, optHeaderStart + 68) else 0

    val archName = when (machine) {
        0x014c -> "x86 (32-bit IA-32)"
        0x8664 -> "x86_64 (AMD64)"
        0xAA64 -> "ARM64 (AArch64)"
        0x01c4 -> "ARMv7 Thumb-2"
        else -> "0x${machine.toString(16)}"
    }
    val subName = when (subsystemCode) {
        2 -> "Windows GUI"
        3 -> "Windows Console (CUI)"
        1 -> "Windows Native Driver"
        else -> "Subsystem #$subsystemCode"
    }
    val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }
    val timeStr = if (timestamp > 0) dateFmt.format(Date(timestamp * 1000L)) else "Zeroed"

    return PeInspectionReport(
        fileName = fileName,
        fileSizeBytes = actualSize,
        sha256 = shaHex,
        isValidMzHeader = true,
        isValidPeSignature = true,
        machineArch = archName,
        subsystem = subName,
        sectionsCount = sections,
        compileTimestampUtc = timeStr,
        compatibilityVerdict = "Valid Windows PE ($archName). Cannot execute natively on Android without an external compatibility runtime."
    )
}

private fun u16le(b: ByteArray, offset: Int): Int =
    (b[offset].toInt() and 0xFF) or ((b[offset + 1].toInt() and 0xFF) shl 8)

private fun u32le(b: ByteArray, offset: Int): Int =
    (b[offset].toInt() and 0xFF) or
        ((b[offset + 1].toInt() and 0xFF) shl 8) or
        ((b[offset + 2].toInt() and 0xFF) shl 16) or
        ((b[offset + 3].toInt() and 0xFF) shl 24)
