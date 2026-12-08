package com.example.core.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val colorTagHex: Long = 0xFFFF9933,
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "browser_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val url: String,
    val localPath: String,
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: String = "QUEUED", // QUEUED, DOWNLOADING, COMPLETED, FAILED, CANCELLED
    val mimeType: String = "application/octet-stream",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String, // YYYY-MM-DD
    val title: String,
    val timeLabel: String,
    val notes: String = ""
)

@Entity(tableName = "recent_files")
data class RecentFileEntity(
    @PrimaryKey val pathOrUri: String,
    val displayName: String,
    val sourceAppId: String,
    val mimeOrExtension: String,
    val openedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "store_apps")
data class StoreAppEntity(
    @PrimaryKey val packageId: String,
    val name: String,
    val category: String,
    val description: String,
    val launchUrl: String,
    val externalStoreUrl: String,
    val version: String,
    val isInstalled: Boolean = false,
    val accentHex: Long = 0xFF2563EB,
    val installedAt: Long = 0L
)

@Entity(tableName = "clock_alarms")
data class ClockAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean = true
)
