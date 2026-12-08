package com.example.ui.desktop

import android.app.Application
import android.webkit.URLUtil
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.BharatRepository
import com.example.core.data.DownloadEntity
import com.example.core.data.NoteEntity
import com.example.core.data.RecentFileEntity
import com.example.core.model.BharatAppId
import com.example.core.model.DesktopIconPosition
import com.example.core.model.DesktopWindow
import com.example.core.model.NotificationCategory
import com.example.core.model.OsNotification
import com.example.core.model.OsSettings
import com.example.core.model.WindowLaunchPayload
import com.example.core.model.WindowSnapMode
import com.example.core.system.AppLauncherManager
import com.example.core.system.BatterySnapshot
import com.example.core.system.NetworkSnapshot
import com.example.core.system.SoundEffectsManager
import com.example.core.system.SystemTelemetryProvider
import com.example.ui.boot.BootPhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

data class DesktopUiState(
    val bootPhase: BootPhase = BootPhase.BOOTING,
    val windows: List<DesktopWindow> = emptyList(),
    val focusedWindowId: String? = null,
    val activeWorkspace: Int = 0,
    val recentApps: List<BharatAppId> = emptyList(),
    val isStartMenuOpen: Boolean = false,
    val isSearchOpen: Boolean = false,
    val isQuickSettingsOpen: Boolean = false,
    val isNotificationCentreOpen: Boolean = false,
    val isAltTabOpen: Boolean = false,
    val altTabIndex: Int = 0,
    val searchQuery: String = "",
    val notifications: List<OsNotification> = emptyList(),
    val battery: BatterySnapshot = BatterySnapshot(),
    val network: NetworkSnapshot = NetworkSnapshot(),
    val volumePercent: Int = 60,
    val statusBannerMessage: String? = null
)

class OsViewModel(application: Application) : AndroidViewModel(application) {
    val repository = BharatRepository(application)
    val telemetry = SystemTelemetryProvider(application)
    val appLauncher = AppLauncherManager(application)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val activeDownloadJobs = mutableMapOf<Long, Job>()
    private var nextZIndex = 10

    val settings: StateFlow<OsSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, OsSettings())

    val pinnedApps: StateFlow<List<BharatAppId>> = repository.pinnedApps
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            BharatAppId.entries.filter { it.pinnedByDefault }
        )

    val desktopShortcuts: StateFlow<List<BharatAppId>> = repository.desktopShortcuts
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            BharatAppId.entries.filter { it.showOnDesktopByDefault }
        )

    val iconPositions: StateFlow<Map<BharatAppId, DesktopIconPosition>> = repository.iconPositions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val notes = repository.notes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val bookmarks = repository.bookmarks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val history = repository.history.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val downloads = repository.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val calendarEvents = repository.calendarEvents.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val recentFiles = repository.recentFiles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val storeApps = repository.storeApps.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val alarms = repository.alarms.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(
        DesktopUiState(
            notifications = listOf(
                OsNotification(
                    id = "welcome_notif",
                    title = "BHARAT OS 1.0 Initialized",
                    message = "All 21 built-in applications, local shell, and SAF file workspace are ready.",
                    category = NotificationCategory.SYSTEM
                )
            )
        )
    )
    val uiState: StateFlow<DesktopUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.bootstrapInitialEnvironment()
            val initialSettings = repository.settings.first()
            if (!initialSettings.bootAnimationEnabled) {
                _uiState.update { it.copy(bootPhase = BootPhase.DESKTOP) }
            }
        }
        viewModelScope.launch {
            telemetry.observeBattery().collect { bat ->
                _uiState.update { it.copy(battery = bat) }
            }
        }
        viewModelScope.launch {
            while (true) {
                val net = telemetry.getNetworkSnapshot()
                val (vol, _) = telemetry.getVolumeInfo()
                _uiState.update { it.copy(network = net, volumePercent = vol) }
                delay(3000L)
            }
        }
    }

    fun onBootComplete() {
        _uiState.update {
            if (it.bootPhase == BootPhase.BOOTING) it.copy(bootPhase = BootPhase.WELCOME) else it
        }
    }

    fun enterDesktop() {
        val currentSettings = settings.value
        SoundEffectsManager.playStartupChime(currentSettings.startupSoundEnabled)
        _uiState.update { it.copy(bootPhase = BootPhase.DESKTOP) }
    }

    fun replayBootScreen() {
        closeAllOverlays()
        _uiState.update { it.copy(bootPhase = BootPhase.BOOTING) }
    }

    fun closeAllOverlays() {
        _uiState.update {
            it.copy(
                isStartMenuOpen = false,
                isSearchOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCentreOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun toggleStartMenu() {
        _uiState.update {
            val next = !it.isStartMenuOpen
            it.copy(
                isStartMenuOpen = next,
                isSearchOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCentreOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun toggleSearchOverlay() {
        _uiState.update {
            val next = !it.isSearchOpen
            it.copy(
                isSearchOpen = next,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCentreOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun toggleQuickSettings() {
        _uiState.update {
            val next = !it.isQuickSettingsOpen
            it.copy(
                isQuickSettingsOpen = next,
                isStartMenuOpen = false,
                isSearchOpen = false,
                isNotificationCentreOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun toggleNotificationCentre() {
        _uiState.update { state ->
            val next = !state.isNotificationCentreOpen
            val updatedNotifs = if (next) state.notifications.map { it.copy(isRead = true) } else state.notifications
            state.copy(
                isNotificationCentreOpen = next,
                notifications = updatedNotifs,
                isStartMenuOpen = false,
                isSearchOpen = false,
                isQuickSettingsOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun switchWorkspace(index: Int) {
        _uiState.update { state ->
            val topInWorkspace = state.windows
                .filter { it.workspaceIndex == index && !it.isMinimized }
                .maxByOrNull { it.zIndex }
            state.copy(
                activeWorkspace = index,
                focusedWindowId = topInWorkspace?.instanceId
            )
        }
    }

    fun openApp(
        appId: BharatAppId,
        payload: WindowLaunchPayload? = null,
        forceNewInstance: Boolean = false
    ) {
        SoundEffectsManager.playTapFeedback(settings.value.appSoundsEnabled)
        _uiState.update { state ->
            val existing = if (!forceNewInstance && payload == null) {
                state.windows.firstOrNull { it.appId == appId && it.workspaceIndex == state.activeWorkspace }
                    ?: state.windows.firstOrNull { it.appId == appId }
            } else null

            val updatedRecent = (listOf(appId) + state.recentApps.filter { it != appId }).take(8)

            if (existing != null) {
                val z = ++nextZIndex
                val updated = state.windows.map { win ->
                    if (win.instanceId == existing.instanceId) {
                        win.copy(isMinimized = false, zIndex = z)
                    } else win
                }
                state.copy(
                    windows = updated,
                    focusedWindowId = existing.instanceId,
                    activeWorkspace = existing.workspaceIndex,
                    recentApps = updatedRecent,
                    isStartMenuOpen = false,
                    isSearchOpen = false,
                    isQuickSettingsOpen = false,
                    isNotificationCentreOpen = false
                )
            } else {
                val offsetStep = (state.windows.size % 6) * 24f
                val z = ++nextZIndex
                val id = "${appId.name}_${UUID.randomUUID().toString().take(6)}"
                val title = payload?.titleOverride?.takeIf { it.isNotBlank() } ?: appId.title
                val newWin = DesktopWindow(
                    instanceId = id,
                    appId = appId,
                    title = title,
                    xDp = 28f + offsetStep,
                    yDp = 24f + offsetStep,
                    widthDp = appId.defaultWidthDp,
                    heightDp = appId.defaultHeightDp,
                    zIndex = z,
                    workspaceIndex = state.activeWorkspace,
                    payload = payload
                )
                state.copy(
                    windows = state.windows + newWin,
                    focusedWindowId = id,
                    recentApps = updatedRecent,
                    isStartMenuOpen = false,
                    isSearchOpen = false,
                    isQuickSettingsOpen = false,
                    isNotificationCentreOpen = false
                )
            }
        }
    }

    fun openFileInAppropriateApp(file: File) {
        val ext = file.extension.lowercase()
        val payload = WindowLaunchPayload(filePath = file.absolutePath, titleOverride = "${file.name}")
        val targetApp = when (ext) {
            "png", "jpg", "jpeg", "webp", "gif", "bmp" -> BharatAppId.IMAGE_VIEWER
            "mp3", "wav", "ogg", "m4a", "mp4", "mkv", "webm" -> BharatAppId.MEDIA_PLAYER
            "pdf" -> BharatAppId.PDF_VIEWER
            "exe", "msi", "dll" -> BharatAppId.EXE_COMPATIBILITY
            else -> BharatAppId.TEXT_EDITOR
        }
        viewModelScope.launch {
            repository.recordRecentFile(file.absolutePath, file.name, targetApp.name, ext)
        }
        openApp(targetApp, payload = payload, forceNewInstance = true)
    }

    fun recordRecentFile(pathOrUri: String, name: String, appId: BharatAppId, ext: String) {
        viewModelScope.launch {
            repository.recordRecentFile(pathOrUri, name, appId.name, ext)
        }
    }

    fun focusWindow(instanceId: String) {
        _uiState.update { state ->
            val target = state.windows.find { it.instanceId == instanceId } ?: return@update state
            val z = ++nextZIndex
            state.copy(
                windows = state.windows.map {
                    if (it.instanceId == instanceId) it.copy(isMinimized = false, zIndex = z) else it
                },
                focusedWindowId = instanceId,
                activeWorkspace = target.workspaceIndex
            )
        }
    }

    fun minimizeWindow(instanceId: String) {
        _uiState.update { state ->
            val updated = state.windows.map {
                if (it.instanceId == instanceId) it.copy(isMinimized = true) else it
            }
            val nextFocus = updated
                .filter { !it.isMinimized && it.workspaceIndex == state.activeWorkspace }
                .maxByOrNull { it.zIndex }?.instanceId
            state.copy(windows = updated, focusedWindowId = nextFocus)
        }
    }

    fun minimizeAllWindows() {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.workspaceIndex == state.activeWorkspace) it.copy(isMinimized = true) else it
                },
                focusedWindowId = null
            )
        }
    }

    fun closeWindow(instanceId: String) {
        _uiState.update { state ->
            val remaining = state.windows.filterNot { it.instanceId == instanceId }
            val nextFocus = remaining
                .filter { !it.isMinimized && it.workspaceIndex == state.activeWorkspace }
                .maxByOrNull { it.zIndex }?.instanceId
            state.copy(windows = remaining, focusedWindowId = nextFocus)
        }
    }

    fun toggleMaximizeWindow(instanceId: String) {
        _uiState.update { state ->
            val z = ++nextZIndex
            val updated = state.windows.map { win ->
                if (win.instanceId != instanceId) win
                else if (win.snapMode == WindowSnapMode.MAXIMIZED || win.snapMode == WindowSnapMode.FULLSCREEN) {
                    win.copy(
                        snapMode = WindowSnapMode.NONE,
                        xDp = win.restoreXDp,
                        yDp = win.restoreYDp,
                        widthDp = win.restoreWidthDp,
                        heightDp = win.restoreHeightDp,
                        zIndex = z
                    )
                } else {
                    win.copy(
                        snapMode = WindowSnapMode.MAXIMIZED,
                        restoreXDp = if (win.snapMode == WindowSnapMode.NONE) win.xDp else win.restoreXDp,
                        restoreYDp = if (win.snapMode == WindowSnapMode.NONE) win.yDp else win.restoreYDp,
                        restoreWidthDp = if (win.snapMode == WindowSnapMode.NONE) win.widthDp else win.restoreWidthDp,
                        restoreHeightDp = if (win.snapMode == WindowSnapMode.NONE) win.heightDp else win.restoreHeightDp,
                        zIndex = z
                    )
                }
            }
            state.copy(windows = updated, focusedWindowId = instanceId)
        }
    }

    fun toggleFullscreenWindow(instanceId: String) {
        _uiState.update { state ->
            val z = ++nextZIndex
            val updated = state.windows.map { win ->
                if (win.instanceId != instanceId) win
                else if (win.snapMode == WindowSnapMode.FULLSCREEN) {
                    win.copy(snapMode = WindowSnapMode.NONE, zIndex = z)
                } else {
                    win.copy(snapMode = WindowSnapMode.FULLSCREEN, zIndex = z)
                }
            }
            state.copy(windows = updated, focusedWindowId = instanceId)
        }
    }

    fun snapWindow(instanceId: String, mode: WindowSnapMode) {
        _uiState.update { state ->
            val z = ++nextZIndex
            val updated = state.windows.map { win ->
                if (win.instanceId != instanceId) win
                else {
                    val nextMode = if (win.snapMode == mode) WindowSnapMode.NONE else mode
                    win.copy(snapMode = nextMode, isMinimized = false, zIndex = z)
                }
            }
            state.copy(windows = updated, focusedWindowId = instanceId)
        }
    }

    fun moveWindow(instanceId: String, deltaXDp: Float, deltaYDp: Float, areaW: Float, areaH: Float) {
        _uiState.update { state ->
            val updated = state.windows.map { win ->
                if (win.instanceId != instanceId) win
                else if (win.snapMode != WindowSnapMode.NONE) win
                else {
                    val newX = (win.xDp + deltaXDp).coerceIn(-win.widthDp * 0.4f, (areaW - 100f).coerceAtLeast(0f))
                    val newY = (win.yDp + deltaYDp).coerceIn(0f, (areaH - 60f).coerceAtLeast(0f))
                    win.copy(xDp = newX, yDp = newY, restoreXDp = newX, restoreYDp = newY)
                }
            }
            state.copy(windows = updated)
        }
    }

    fun resizeWindow(instanceId: String, deltaWDp: Float, deltaHDp: Float, areaW: Float, areaH: Float) {
        _uiState.update { state ->
            val updated = state.windows.map { win ->
                if (win.instanceId != instanceId) win
                else {
                    val newW = (win.widthDp + deltaWDp).coerceIn(300f, areaW.coerceAtLeast(320f))
                    val newH = (win.heightDp + deltaHDp).coerceIn(240f, areaH.coerceAtLeast(260f))
                    win.copy(
                        snapMode = WindowSnapMode.NONE,
                        widthDp = newW,
                        heightDp = newH,
                        restoreWidthDp = newW,
                        restoreHeightDp = newH
                    )
                }
            }
            state.copy(windows = updated)
        }
    }

    fun cycleAltTab(openIfClosed: Boolean = true) {
        _uiState.update { state ->
            val list = state.windows
            if (list.isEmpty()) return@update state
            if (!state.isAltTabOpen && openIfClosed) {
                val ordered = list.sortedByDescending { it.zIndex }
                val nextIdx = if (ordered.size > 1) 1 else 0
                state.copy(isAltTabOpen = true, altTabIndex = nextIdx)
            } else {
                val nextIdx = (state.altTabIndex + 1) % list.size
                state.copy(altTabIndex = nextIdx)
            }
        }
    }

    fun commitAltTabSelection() {
        val state = _uiState.value
        val ordered = state.windows.sortedByDescending { it.zIndex }
        val chosen = ordered.getOrNull(state.altTabIndex)
        _uiState.update { it.copy(isAltTabOpen = false) }
        if (chosen != null) focusWindow(chosen.instanceId)
    }

    fun dismissAltTab() {
        _uiState.update { it.copy(isAltTabOpen = false) }
    }

    fun addNotification(
        title: String,
        message: String,
        sourceApp: BharatAppId? = null,
        category: NotificationCategory = NotificationCategory.SYSTEM
    ) {
        SoundEffectsManager.playNotificationChime(settings.value.notificationSoundEnabled)
        val notif = OsNotification(
            id = UUID.randomUUID().toString(),
            title = title,
            message = message,
            sourceApp = sourceApp,
            category = category
        )
        _uiState.update {
            it.copy(
                notifications = (listOf(notif) + it.notifications).take(40),
                statusBannerMessage = "$title — $message"
            )
        }
        viewModelScope.launch {
            delay(3200L)
            _uiState.update { cur ->
                if (cur.statusBannerMessage == "$title — $message") cur.copy(statusBannerMessage = null) else cur
            }
        }
    }

    fun clearNotifications() {
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    fun setVolumePercent(percent: Int) {
        telemetry.setMusicVolumePercent(percent)
        _uiState.update { it.copy(volumePercent = percent.coerceIn(0, 100)) }
    }

    fun updateSettings(transform: (OsSettings) -> OsSettings) {
        viewModelScope.launch { repository.settingsStore.updateSettings(transform) }
    }

    fun togglePinnedApp(appId: BharatAppId) {
        viewModelScope.launch {
            val current = pinnedApps.value
            val updated = if (appId in current) current - appId else current + appId
            repository.settingsStore.setPinnedApps(updated)
        }
    }

    fun toggleDesktopShortcut(appId: BharatAppId) {
        viewModelScope.launch {
            val current = desktopShortcuts.value
            val updated = if (appId in current) current - appId else current + appId
            repository.settingsStore.setDesktopShortcuts(updated)
        }
    }

    fun saveDesktopIconPosition(appId: BharatAppId, x: Float, y: Float) {
        viewModelScope.launch {
            repository.settingsStore.saveIconPosition(appId, x, y)
        }
    }

    fun resetDesktopIconPositions() {
        viewModelScope.launch {
            repository.settingsStore.resetIconPositions()
        }
    }

    fun startRealDownload(url: String, suggestedName: String? = null, mimeType: String? = null) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            addNotification("Download Blocked", "Only HTTP/HTTPS URLs can be downloaded.", BharatAppId.DOWNLOAD_MANAGER, NotificationCategory.SECURITY)
            return
        }
        val downloadsDir = File(getApplication<Application>().filesDir, "BharatHome/Downloads").apply { mkdirs() }
        val guessedName = (suggestedName?.takeIf { it.isNotBlank() }
            ?: URLUtil.guessFileName(cleanUrl, null, mimeType))
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "download_${System.currentTimeMillis()}" }
        val targetFile = File(downloadsDir, guessedName)

        viewModelScope.launch {
            val initial = DownloadEntity(
                fileName = guessedName,
                url = cleanUrl,
                localPath = targetFile.absolutePath,
                status = "DOWNLOADING",
                mimeType = mimeType ?: "application/octet-stream"
            )
            val id = repository.insertDownload(initial)
            addNotification("Download Started", guessedName, BharatAppId.DOWNLOAD_MANAGER, NotificationCategory.DOWNLOAD)

            val job = launch(Dispatchers.IO) {
                try {
                    val req = Request.Builder().url(cleanUrl).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            repository.updateDownload(initial.copy(id = id, status = "FAILED"))
                            addNotification("Download Failed", "$guessedName (HTTP ${resp.code})", BharatAppId.DOWNLOAD_MANAGER, NotificationCategory.DOWNLOAD)
                            return@use
                        }
                        val body = resp.body ?: throw IllegalStateException("Empty response body")
                        val total = body.contentLength().coerceAtLeast(0L)
                        var downloaded = 0L
                        var lastUiUpdate = 0L

                        body.byteStream().use { input ->
                            FileOutputStream(targetFile).use { output ->
                                val buf = ByteArray(8192)
                                while (true) {
                                    val read = input.read(buf)
                                    if (read == -1) break
                                    output.write(buf, 0, read)
                                    downloaded += read
                                    val now = System.currentTimeMillis()
                                    if (now - lastUiUpdate > 350L) {
                                        lastUiUpdate = now
                                        repository.updateDownload(
                                            initial.copy(
                                                id = id,
                                                totalBytes = total,
                                                downloadedBytes = downloaded,
                                                status = "DOWNLOADING"
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        repository.updateDownload(
                            initial.copy(
                                id = id,
                                totalBytes = if (total > 0) total else downloaded,
                                downloadedBytes = downloaded,
                                status = "COMPLETED"
                            )
                        )
                        addNotification("Download Complete", guessedName, BharatAppId.DOWNLOAD_MANAGER, NotificationCategory.DOWNLOAD)
                    }
                } catch (t: Throwable) {
                    repository.updateDownload(initial.copy(id = id, status = "FAILED"))
                    addNotification("Download Error", "$guessedName: ${t.message ?: "Cancelled"}", BharatAppId.DOWNLOAD_MANAGER, NotificationCategory.DOWNLOAD)
                } finally {
                    activeDownloadJobs.remove(id)
                }
            }
            activeDownloadJobs[id] = job
        }
    }

    fun cancelDownload(download: DownloadEntity) {
        activeDownloadJobs[download.id]?.cancel()
        activeDownloadJobs.remove(download.id)
        viewModelScope.launch {
            repository.updateDownload(download.copy(status = "CANCELLED"))
        }
    }

    fun createQuickNote(title: String, body: String) {
        viewModelScope.launch {
            repository.upsertNote(NoteEntity(title = title, content = body))
            addNotification("Note Saved", title, BharatAppId.NOTES, NotificationCategory.APP)
        }
    }
}
