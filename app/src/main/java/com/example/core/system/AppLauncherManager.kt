package com.example.core.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings

data class InstalledAndroidApp(
    val packageName: String,
    val label: String,
    val versionName: String,
    val isSystemApp: Boolean,
    val firstInstallTime: Long,
    val icon: Drawable?
)

data class ApkInspectionResult(
    val packageName: String,
    val appLabel: String,
    val versionName: String,
    val canRequestPackageInstalls: Boolean
)

class AppLauncherManager(private val context: Context) {

    fun loadInstalledApps(): List<InstalledAndroidApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seen = HashSet<String>()
        return resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (!seen.add(pkg)) return@mapNotNull null
            val pkgInfo: PackageInfo? = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
            }.getOrNull()
            val appFlags = info.activityInfo?.applicationInfo?.flags ?: 0
            InstalledAndroidApp(
                packageName = pkg,
                label = info.loadLabel(pm).toString(),
                versionName = pkgInfo?.versionName ?: "1.0",
                isSystemApp = (appFlags and ApplicationInfo.FLAG_SYSTEM) != 0,
                firstInstallTime = pkgInfo?.firstInstallTime ?: 0L,
                icon = runCatching { info.loadIcon(pm) }.getOrNull()
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun launchApp(packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun openAppSettings(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun requestUninstall(packageName: String): Boolean {
        if (packageName == context.packageName) return false
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openExternalUrl(url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun inspectLocalApk(localFilePath: String): ApkInspectionResult? {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(localFilePath, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(localFilePath, 0)
        } ?: return null
        val appInfo = info.applicationInfo?.apply {
            sourceDir = localFilePath
            publicSourceDir = localFilePath
        }
        val label = appInfo?.loadLabel(pm)?.toString() ?: info.packageName
        return ApkInspectionResult(
            packageName = info.packageName,
            appLabel = label,
            versionName = info.versionName ?: "Unknown",
            canRequestPackageInstalls = canRequestPackageInstalls()
        )
    }
}
