package com.example.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaType
import com.example.domain.model.PlaylistSourceType
import com.example.domain.model.PlaylistSyncStatus

class SaimoTypeConverters {
    @TypeConverter fun fromSourceType(v: PlaylistSourceType): String = v.name
    @TypeConverter fun toSourceType(v: String): PlaylistSourceType = PlaylistSourceType.valueOf(v)

    @TypeConverter fun fromSyncStatus(v: PlaylistSyncStatus): String = v.name
    @TypeConverter fun toSyncStatus(v: String): PlaylistSyncStatus = PlaylistSyncStatus.valueOf(v)

    @TypeConverter fun fromMediaType(v: MediaType): String = v.name
    @TypeConverter fun toMediaType(v: String): MediaType = MediaType.valueOf(v)

    @TypeConverter fun fromDownloadStatus(v: DownloadStatus): String = v.name
    @TypeConverter fun toDownloadStatus(v: String): DownloadStatus = DownloadStatus.valueOf(v)
}

@Database(
    entities = [
        PlaylistEntity::class,
        MediaItemEntity::class,
        ProfileEntity::class,
        FavoriteEntity::class,
        WatchHistoryEntity::class,
        EpgProgramEntity::class,
        EpgReminderEntity::class,
        DownloadEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(SaimoTypeConverters::class)
abstract class SaimoDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun mediaDao(): MediaDao
    abstract fun profileDao(): ProfileDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun historyDao(): HistoryDao
    abstract fun epgDao(): EpgDao
    abstract fun downloadDao(): DownloadDao
}
