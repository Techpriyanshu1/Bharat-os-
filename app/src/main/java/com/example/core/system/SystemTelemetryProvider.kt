package com.example.core.system

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Debug
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File

data class BatterySnapshot(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false,
    val chargeSource: String = "Battery",
    val temperatureC: Float = 0f,
    val voltageMv: Int = 0,
    val healthLabel: String = "Unknown",
    val technology: String = "Li-ion"
)

data class NetworkSnapshot(
    val isConnected: Boolean = false,
    val transportLabel: String = "Offline",
    val isMetered: Boolean = false,
    val downstreamKbps: Int = 0,
    val upstreamKbps: Int = 0
)

data class SystemTelemetrySnapshot(
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val isLowMemory: Boolean,
    val appHeapUsedBytes: Long,
    val appHeapMaxBytes: Long,
    val appNativePssKb: Int,
    val storageTotalBytes: Long,
    val storageAvailableBytes: Long,
    val appFilesSizeBytes: Long,
    val appCacheSizeBytes: Long,
    val cpuCores: Int,
    val supportedAbis: String,
    val cpuHardwareModel: String,
    val cpuGovernorOrRestrictedNote: String,
    val kernelVersion: String,
    val androidVersion: String,
    val deviceModel: String,
    val battery: BatterySnapshot,
    val network: NetworkSnapshot,
    val volumePercent: Int,
    val maxVolume: Int,
    val runningProcessesCount: Int,
    val runningProcessSummaries: List<String>
)

class SystemTelemetryProvider(private val context: Context) {

    fun observeBattery(): Flow<BatterySnapshot> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent != null) trySend(parseBatteryIntent(intent))
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = context.registerReceiver(receiver, filter)
        if (sticky != null) {
            trySend(parseBatteryIntent(sticky))
        }
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private fun parseBatteryIntent(intent: Intent): BatterySnapshot {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val source = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> if (isCharging) "Charging" else "Battery"
        }
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Unknown"
        val health = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
        return BatterySnapshot(
            levelPercent = pct,
            isCharging = isCharging,
            chargeSource = source,
            temperatureC = tempTenths / 10f,
            voltageMv = voltage,
            healthLabel = health,
            technology = tech
        )
    }

    fun getNetworkSnapshot(): NetworkSnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkSnapshot()
        val active = cm.activeNetwork ?: return NetworkSnapshot()
        val caps = cm.getNetworkCapabilities(active) ?: return NetworkSnapshot()
        val connected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Connected"
        }
        val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        return NetworkSnapshot(
            isConnected = connected,
            transportLabel = if (connected) transport else "Offline",
            isMetered = metered,
            downstreamKbps = caps.linkDownstreamBandwidthKbps.coerceAtLeast(0),
            upstreamKbps = caps.linkUpstreamBandwidthKbps.coerceAtLeast(0)
        )
    }

    fun getVolumeInfo(): Pair<Int, Int> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return 50 to 15
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val pct = ((current * 100f) / max).toInt().coerceIn(0, 100)
        return pct to max
    }

    fun setMusicVolumePercent(percent: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt().coerceIn(0, max)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    fun readFullSnapshot(latestBattery: BatterySnapshot): SystemTelemetrySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val runtime = Runtime.getRuntime()
        val heapUsed = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val heapMax = runtime.maxMemory()

        val debugMem = Debug.MemoryInfo()
        Debug.getMemoryInfo(debugMem)

        val dataStats = StatFs(Environment.getDataDirectory().path)
        val storageTotal = dataStats.totalBytes
        val storageAvail = dataStats.availableBytes

        val appFilesSize = folderSizeBytes(context.filesDir)
        val appCacheSize = folderSizeBytes(context.cacheDir)

        val cpuHardware = readCpuHardwareInfo()
        val cpuNote = checkProcStatAvailability()
        val kernel = System.getProperty("os.version") ?: "Linux (Android)"

        val procs = am?.runningAppProcesses.orEmpty()
        val procSummaries = procs.map {
            "${it.processName} (pid=${it.pid}, importance=${importanceLabel(it.importance)})"
        }

        val (volPct, maxVol) = getVolumeInfo()

        return SystemTelemetrySnapshot(
            totalRamBytes = memInfo.totalMem,
            availableRamBytes = memInfo.availMem,
            isLowMemory = memInfo.lowMemory,
            appHeapUsedBytes = heapUsed,
            appHeapMaxBytes = heapMax,
            appNativePssKb = debugMem.totalPss,
            storageTotalBytes = storageTotal,
            storageAvailableBytes = storageAvail,
            appFilesSizeBytes = appFilesSize,
            appCacheSizeBytes = appCacheSize,
            cpuCores = runtime.availableProcessors(),
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            cpuHardwareModel = cpuHardware,
            cpuGovernorOrRestrictedNote = cpuNote,
            kernelVersion = kernel,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            battery = latestBattery,
            network = getNetworkSnapshot(),
            volumePercent = volPct,
            maxVolume = maxVol,
            runningProcessesCount = procs.size,
            runningProcessSummaries = procSummaries
        )
    }

    private fun readCpuHardwareInfo(): String {
        return runCatching {
            val file = File("/proc/cpuinfo")
            if (!file.canRead()) return "${Build.HARDWARE} (${Build.BOARD})"
            val lines = file.readLines()
            val model = lines.firstOrNull {
                it.startsWith("Hardware", ignoreCase = true) || it.startsWith("model name", ignoreCase = true)
            }?.substringAfter(":")?.trim()
            model?.takeIf { it.isNotBlank() } ?: "${Build.HARDWARE} (${Build.BOARD})"
        }.getOrElse { "${Build.HARDWARE} (${Build.BOARD})" }
    }

    private fun checkProcStatAvailability(): String {
        return runCatching {
            val stat = File("/proc/stat")
            if (stat.canRead() && stat.readLines().any { it.startsWith("cpu ") }) {
                "/proc/stat readable in current sandbox"
            } else {
                "Per-core kernel CPU usage (/proc/stat) is restricted by Android SELinux on API 26+ for standard apps"
            }
        }.getOrElse {
            "Per-core kernel CPU telemetry restricted by Android sandbox"
        }
    }

    private fun importanceLabel(imp: Int): String = when (imp) {
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND -> "Foreground"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE -> "Visible"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_SERVICE -> "Service"
        ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED -> "Cached"
        else -> "Background"
    }

    fun folderSizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { folderSizeBytes(it) } ?: 0L
    }

    fun clearAppCache(): Long {
        val before = folderSizeBytes(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        return before
    }
}
