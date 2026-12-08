package com.example.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        NoteEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        DownloadEntity::class,
        CalendarEventEntity::class,
        RecentFileEntity::class,
        StoreAppEntity::class,
        ClockAlarmEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BharatDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun browserDao(): BrowserDao
    abstract fun downloadDao(): DownloadDao
    abstract fun calendarDao(): CalendarDao
    abstract fun recentFileDao(): RecentFileDao
    abstract fun storeAppDao(): StoreAppDao
    abstract fun alarmDao(): AlarmDao

    companion object {
        @Volatile
        private var INSTANCE: BharatDatabase? = null

        fun getInstance(context: Context): BharatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BharatDatabase::class.java,
                    "bharat_os.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
