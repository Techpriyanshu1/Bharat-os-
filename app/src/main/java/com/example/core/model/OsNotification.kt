package com.example.core.model

enum class NotificationCategory {
    SYSTEM,
    DOWNLOAD,
    SECURITY,
    APP
}

data class OsNotification(
    val id: String,
    val title: String,
    val message: String,
    val sourceApp: BharatAppId? = null,
    val category: NotificationCategory = NotificationCategory.SYSTEM,
    val timestampMs: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

data class DesktopIconPosition(
    val appId: BharatAppId,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)
