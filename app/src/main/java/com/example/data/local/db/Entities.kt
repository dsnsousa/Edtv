package com.example.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaType
import com.example.domain.model.PlaylistSourceType
import com.example.domain.model.PlaylistSyncStatus

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sourceType: PlaylistSourceType,
    val encryptedSourceData: String, // Encrypted URL, SAF URI, or JSON server config
    val encryptedUsername: String = "",
    val encryptedPassword: String = "",
    val sourceLabel: String, // Redacted label for UI display
    val epgUrl: String? = null,
    val isActive: Boolean = true,
    val status: PlaylistSyncStatus = PlaylistSyncStatus.CONNECTED,
    val statusMessage: String? = null,
    val itemCount: Int = 0,
    val lastUpdatedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "media_items",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["type", "category"]),
        Index(value = ["seriesName"]),
        Index(value = ["tvgId"])
    ]
)
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val externalId: String,
    val title: String,
    val type: MediaType,
    val category: String,
    val logoUrl: String? = null,
    val backdropUrl: String? = null,
    val streamUrl: String,
    val channelNumber: Int? = null,
    val tvgId: String? = null,
    val year: Int? = null,
    val genre: String? = null,
    val rating: String? = null,
    val ageRatingNumeric: Int? = null,
    val description: String? = null,
    val durationMinutes: Int? = null,
    val seriesName: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val introStartMs: Long? = null,
    val introEndMs: Long? = null,
    val recapStartMs: Long? = null,
    val recapEndMs: Long? = null,
    val isAnime: Boolean = false,
    val allowOfflineDownload: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarKey: String,
    val isKids: Boolean = false,
    val maxAgeRating: Int = 18,
    val pinHash: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "favorites",
    primaryKeys = ["profileId", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["mediaId"])]
)
data class FavoriteEntity(
    val profileId: Long,
    val mediaId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "watch_history",
    primaryKeys = ["profileId", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["mediaId"]), Index(value = ["watchedAt"])]
)
data class WatchHistoryEntity(
    val profileId: Long,
    val mediaId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val watchedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "epg_programs",
    indices = [Index(value = ["channelId", "startTimeMs", "endTimeMs"])]
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: String,
    val title: String,
    val description: String? = null,
    val category: String? = null,
    val startTimeMs: Long,
    val endTimeMs: Long
)

@Entity(tableName = "epg_reminders")
data class EpgReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val channelId: String,
    val channelName: String,
    val programTitle: String,
    val startTimeMs: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloads",
    indices = [Index(value = ["mediaId"], unique = true)]
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaId: Long,
    val title: String,
    val posterUrl: String?,
    val mediaType: MediaType,
    val streamUrl: String,
    val localFilePath: String?,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val errorMessage: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
