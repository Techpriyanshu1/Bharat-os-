package com.example.core.data

import android.content.Context
import com.example.core.model.BharatAppId
import com.example.core.model.DesktopIconPosition
import com.example.core.model.OsSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File

class BharatRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = BharatDatabase.getInstance(appContext)
    val settingsStore = SettingsDataStore(appContext)

    val notes: Flow<List<NoteEntity>> = db.noteDao().getAllNotes()
    val bookmarks: Flow<List<BookmarkEntity>> = db.browserDao().getBookmarks()
    val history: Flow<List<HistoryEntity>> = db.browserDao().getHistory()
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().getAllDownloads()
    val calendarEvents: Flow<List<CalendarEventEntity>> = db.calendarDao().getAllEvents()
    val recentFiles: Flow<List<RecentFileEntity>> = db.recentFileDao().getRecentFiles()
    val storeApps: Flow<List<StoreAppEntity>> = db.storeAppDao().getAllStoreApps()
    val alarms: Flow<List<ClockAlarmEntity>> = db.alarmDao().getAllAlarms()

    val settings: Flow<OsSettings> = settingsStore.settingsFlow
    val pinnedApps: Flow<List<BharatAppId>> = settingsStore.pinnedAppsFlow
    val desktopShortcuts: Flow<List<BharatAppId>> = settingsStore.desktopShortcutsFlow
    val iconPositions: Flow<Map<BharatAppId, DesktopIconPosition>> = settingsStore.iconPositionsFlow

    suspend fun bootstrapInitialEnvironment() {
        // Seed Bharat Home workspace directories on first launch
        val homeDir = File(appContext.filesDir, "BharatHome")
        listOf("Documents", "Downloads", "Pictures", "Projects", "Notes").forEach { sub ->
            File(homeDir, sub).mkdirs()
        }
        val readme = File(homeDir, "Documents/Welcome_BharatOS.txt")
        if (!readme.exists()) {
            readme.writeText(
                """
                Welcome to BHARAT OS 1.0
                ========================
                Your Indian-inspired native Android desktop environment.

                Directories in BharatHome:
                - Documents : Text files, notes exports, and documents
                - Downloads : Files downloaded by Bharat Browser & Download Manager
                - Pictures  : Saved images
                - Projects  : Shell scripts and workspace files

                Tip: Open File Explorer and tap "Mount External Folder" to browse
                device folders via Android Storage Access Framework.
                """.trimIndent()
            )
        }
        val sampleScript = File(homeDir, "Projects/sysinfo.sh")
        if (!sampleScript.exists()) {
            sampleScript.writeText(
                """
                #!/system/bin/sh
                echo "Host kernel: $(uname -a)"
                echo "Working dir: $(pwd)"
                echo "Date: $(date)"
                """.trimIndent()
            )
        }

        // Seed default bookmarks if empty
        if (db.browserDao().getBookmarks().first().isEmpty()) {
            listOf(
                BookmarkEntity(title = "Wikipedia India", url = "https://en.wikipedia.org/wiki/India"),
                BookmarkEntity(title = "ISRO Official", url = "https://www.isro.gov.in"),
                BookmarkEntity(title = "Android Developers", url = "https://developer.android.com"),
                BookmarkEntity(title = "OpenStreetMap India", url = "https://www.openstreetmap.org/#map=5/21.00/78.00"),
                BookmarkEntity(title = "DuckDuckGo", url = "https://duckduckgo.com")
            ).forEach { db.browserDao().insertBookmark(it) }
        }

        // Seed initial Store catalog of real modular Web Apps / Utilities
        db.storeAppDao().seedApps(
            listOf(
                StoreAppEntity(
                    packageId = "in.bharatos.wikipedia",
                    name = "Wikipedia Reader",
                    category = "Knowledge",
                    description = "Full-featured encyclopedia web workspace running inside Bharat OS.",
                    launchUrl = "https://en.wikipedia.org",
                    externalStoreUrl = "https://play.google.com/store/apps/details?id=org.wikipedia",
                    version = "2.7.5",
                    isInstalled = true,
                    accentHex = 0xFF334155,
                    installedAt = System.currentTimeMillis()
                ),
                StoreAppEntity(
                    packageId = "in.bharatos.isro",
                    name = "ISRO Space Portal",
                    category = "Science",
                    description = "Track Indian Space Research Organisation missions, launches, and updates.",
                    launchUrl = "https://www.isro.gov.in",
                    externalStoreUrl = "https://www.isro.gov.in",
                    version = "1.0.4",
                    isInstalled = false,
                    accentHex = 0xFFFF9933
                ),
                StoreAppEntity(
                    packageId = "in.bharatos.github",
                    name = "GitHub Workspace",
                    category = "Developer",
                    description = "Browse repositories, pull requests, and open-source code inside Bharat Browser.",
                    launchUrl = "https://github.com",
                    externalStoreUrl = "https://play.google.com/store/apps/details?id=com.github.android",
                    version = "1.180.0",
                    isInstalled = false,
                    accentHex = 0xFF1E293B
                ),
                StoreAppEntity(
                    packageId = "in.bharatos.photopea",
                    name = "Photopea Studio",
                    category = "Media",
                    description = "Browser-based raster & vector image editor supporting PSD, PNG, and SVG.",
                    launchUrl = "https://www.photopea.com",
                    externalStoreUrl = "https://www.photopea.com",
                    version = "5.6",
                    isInstalled = false,
                    accentHex = 0xFF0D9488
                ),
                StoreAppEntity(
                    packageId = "in.bharatos.osm",
                    name = "Bharat Maps (OSM)",
                    category = "Utilities",
                    description = "Open-source interactive world and India maps powered by OpenStreetMap.",
                    launchUrl = "https://www.openstreetmap.org/#map=5/22.35/78.66",
                    externalStoreUrl = "https://f-droid.org/packages/net.osmand.plus/",
                    version = "4.8.0",
                    isInstalled = true,
                    accentHex = 0xFF16A34A,
                    installedAt = System.currentTimeMillis()
                ),
                StoreAppEntity(
                    packageId = "in.bharatos.libre",
                    name = "MDN Web Docs",
                    category = "Developer",
                    description = "Comprehensive web engineering and JavaScript/CSS reference library.",
                    launchUrl = "https://developer.mozilla.org",
                    externalStoreUrl = "https://developer.mozilla.org",
                    version = "2026.1",
                    isInstalled = false,
                    accentHex = 0xFF2563EB
                ),
                StoreAppEntity(
                    packageId = "in.bharatos.termux_fdroid",
                    name = "Termux (F-Droid)",
                    category = "Developer",
                    description = "External Linux terminal & package environment via official F-Droid release page.",
                    launchUrl = "https://f-droid.org/packages/com.termux/",
                    externalStoreUrl = "https://f-droid.org/packages/com.termux/",
                    version = "0.118.1",
                    isInstalled = false,
                    accentHex = 0xFF0F172A
                )
            )
        )

        // Seed a welcome note if empty
        if (db.noteDao().getAllNotes().first().isEmpty()) {
            db.noteDao().upsertNote(
                NoteEntity(
                    title = "BHARAT OS 1.0 Quick Guide",
                    content = "• Drag window title bars to move windows\n• Drag bottom-right corner handle to resize\n• Tap Snap Left / Snap Right / Maximize in title bar\n• Use Alt+Tab (or Task Switcher) to switch apps\n• Long-press desktop for context menu",
                    colorTagHex = 0xFFFF9933,
                    isPinned = true
                )
            )
        }
    }

    suspend fun upsertNote(note: NoteEntity): Long = db.noteDao().upsertNote(note)
    suspend fun deleteNote(id: Long) = db.noteDao().deleteNote(id)

    suspend fun addBookmark(title: String, url: String) =
        db.browserDao().insertBookmark(BookmarkEntity(title = title.ifBlank { url }, url = url))
    suspend fun removeBookmark(id: Long) = db.browserDao().deleteBookmark(id)
    suspend fun removeBookmarkByUrl(url: String) = db.browserDao().deleteBookmarkByUrl(url)
    suspend fun recordHistory(title: String, url: String) =
        db.browserDao().insertHistory(HistoryEntity(title = title.ifBlank { url }, url = url))
    suspend fun clearHistory() = db.browserDao().clearHistory()

    suspend fun insertDownload(download: DownloadEntity): Long = db.downloadDao().insertDownload(download)
    suspend fun updateDownload(download: DownloadEntity) = db.downloadDao().updateDownload(download)
    suspend fun deleteDownload(id: Long) = db.downloadDao().deleteDownload(id)
    suspend fun clearFinishedDownloads() = db.downloadDao().clearFinishedDownloads()

    suspend fun upsertCalendarEvent(event: CalendarEventEntity) = db.calendarDao().upsertEvent(event)
    suspend fun deleteCalendarEvent(id: Long) = db.calendarDao().deleteEvent(id)

    suspend fun recordRecentFile(pathOrUri: String, displayName: String, sourceAppId: String, mimeOrExt: String) =
        db.recentFileDao().upsertRecentFile(
            RecentFileEntity(
                pathOrUri = pathOrUri,
                displayName = displayName,
                sourceAppId = sourceAppId,
                mimeOrExtension = mimeOrExt
            )
        )
    suspend fun clearRecentFiles() = db.recentFileDao().clearRecentFiles()

    suspend fun setStoreAppInstalled(packageId: String, installed: Boolean) =
        db.storeAppDao().setInstalled(
            packageId = packageId,
            installed = installed,
            timestamp = if (installed) System.currentTimeMillis() else 0L
        )

    suspend fun upsertAlarm(alarm: ClockAlarmEntity) = db.alarmDao().upsertAlarm(alarm)
    suspend fun deleteAlarm(id: Long) = db.alarmDao().deleteAlarm(id)
}
