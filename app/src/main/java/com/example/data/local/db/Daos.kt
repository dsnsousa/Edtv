package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaType
import com.example.domain.model.PlaylistSyncStatus
import kotlinx.coroutines.flow.Flow

data class MediaWithHistoryRow(
    @Embedded val media: MediaItemEntity,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val watchedAt: Long
)

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists")
    suspend fun getAllOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlists WHERE isActive = 1")
    suspend fun getActiveOnce(): List<PlaylistEntity>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PlaylistEntity?

    @Query("SELECT COUNT(*) FROM playlists")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(playlist: PlaylistEntity): Long

    @Update
    suspend fun update(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE playlists SET isActive = :active, status = :status WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean, status: PlaylistSyncStatus)

    @Query("UPDATE playlists SET epgUrl = :epgUrl WHERE id = :id")
    suspend fun updateEpgUrl(id: Long, epgUrl: String?)

    @Query("UPDATE playlists SET status = :status, statusMessage = :message, itemCount = :count, lastUpdatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSyncResult(id: Long, status: PlaylistSyncStatus, message: String?, count: Int, updatedAt: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM playlists")
    suspend fun deleteAll()
}

@Dao
interface MediaDao {
    @Query("""
        SELECT m.* FROM media_items m
        INNER JOIN playlists p ON m.playlistId = p.id
        WHERE p.isActive = 1 AND m.type = :type
        ORDER BY m.channelNumber ASC, m.title ASC
    """)
    fun observeActiveByType(type: MediaType): Flow<List<MediaItemEntity>>

    @Query("""
        SELECT m.* FROM media_items m
        INNER JOIN playlists p ON m.playlistId = p.id
        WHERE p.isActive = 1 AND m.type = :type
        ORDER BY m.addedAt DESC
        LIMIT :limit
    """)
    fun observeRecentByType(type: MediaType, limit: Int): Flow<List<MediaItemEntity>>

    @Query("""
        SELECT DISTINCT m.category FROM media_items m
        INNER JOIN playlists p ON m.playlistId = p.id
        WHERE p.isActive = 1
        ORDER BY m.category ASC
    """)
    fun observeActiveCategories(): Flow<List<String>>

    @Query("""
        SELECT m.* FROM media_items m
        INNER JOIN playlists p ON m.playlistId = p.id
        WHERE p.isActive = 1 AND m.type = 'SERIES' AND m.seriesName = :seriesName
        ORDER BY m.seasonNumber ASC, m.episodeNumber ASC, m.title ASC
    """)
    fun observeSeriesEpisodes(seriesName: String): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<MediaItemEntity?>

    @Query("""
        SELECT m.* FROM media_items m
        INNER JOIN playlists p ON m.playlistId = p.id
        WHERE p.isActive = 1 AND (m.title LIKE '%' || :query || '%' OR m.category LIKE '%' || :query || '%')
        LIMIT 80
    """)
    fun searchActive(query: String): Flow<List<MediaItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MediaItemEntity>)

    @Query("DELETE FROM media_items WHERE playlistId = :playlistId")
    suspend fun deleteByPlaylist(playlistId: Long)

    @Query("DELETE FROM media_items")
    suspend fun deleteAll()
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProfileEntity?

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ProfileEntity): Long

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM profiles")
    suspend fun deleteAll()
}

@Dao
interface FavoriteDao {
    @Query("""
        SELECT m.* FROM media_items m
        INNER JOIN favorites f ON m.id = f.mediaId
        INNER JOIN playlists p ON m.playlistId = p.id
        WHERE f.profileId = :profileId AND p.isActive = 1
        ORDER BY f.addedAt DESC
    """)
    fun observeFavorites(profileId: Long): Flow<List<MediaItemEntity>>

    @Query("SELECT mediaId FROM favorites WHERE profileId = :profileId")
    fun observeFavoriteIds(profileId: Long): Flow<List<Long>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE profileId = :profileId AND mediaId = :mediaId)")
    fun observeIsFavorite(profileId: Long, mediaId: Long): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE profileId = :profileId AND mediaId = :mediaId")
    suspend fun remove(profileId: Long, mediaId: Long)

    @Query("DELETE FROM favorites WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: Long)
}

@Dao
interface HistoryDao {
    @Query("""
        SELECT m.*, h.positionMs, h.durationMs, h.completed, h.watchedAt
        FROM watch_history h
        INNER JOIN media_items m ON m.id = h.mediaId
        INNER JOIN playlists p ON m.playlistId = p.id
        WHERE h.profileId = :profileId AND p.isActive = 1
        ORDER BY h.watchedAt DESC
        LIMIT :limit
    """)
    fun observeHistory(profileId: Long, limit: Int = 60): Flow<List<MediaWithHistoryRow>>

    @Query("""
        SELECT m.*, h.positionMs, h.durationMs, h.completed, h.watchedAt
        FROM watch_history h
        INNER JOIN media_items m ON m.id = h.mediaId
        INNER JOIN playlists p ON m.playlistId = p.id
        WHERE h.profileId = :profileId AND p.isActive = 1 AND h.completed = 0 AND h.positionMs > 5000 AND m.type != 'LIVE'
        ORDER BY h.watchedAt DESC
        LIMIT 20
    """)
    fun observeContinueWatching(profileId: Long): Flow<List<MediaWithHistoryRow>>

    @Query("""
        SELECT m.*, h.positionMs, h.durationMs, h.completed, h.watchedAt
        FROM watch_history h
        INNER JOIN media_items m ON m.id = h.mediaId
        INNER JOIN playlists p ON m.playlistId = p.id
        WHERE h.profileId = :profileId AND p.isActive = 1 AND m.type = 'LIVE'
        ORDER BY h.watchedAt DESC
        LIMIT 15
    """)
    fun observeRecentChannels(profileId: Long): Flow<List<MediaWithHistoryRow>>

    @Query("SELECT * FROM watch_history WHERE profileId = :profileId AND mediaId = :mediaId LIMIT 1")
    suspend fun getProgress(profileId: Long, mediaId: Long): WatchHistoryEntity?

    @Query("SELECT mediaId FROM watch_history WHERE profileId = :profileId AND completed = 1")
    fun observeCompletedMediaIds(profileId: Long): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WatchHistoryEntity)

    @Query("DELETE FROM watch_history WHERE profileId = :profileId")
    suspend fun clearForProfile(profileId: Long)
}

@Dao
interface EpgDao {
    @Query("""
        SELECT * FROM epg_programs
        WHERE channelId = :channelId AND endTimeMs >= :fromTimeMs
        ORDER BY startTimeMs ASC
        LIMIT :limit
    """)
    fun observeChannelPrograms(channelId: String, fromTimeMs: Long, limit: Int = 20): Flow<List<EpgProgramEntity>>

    @Query("""
        SELECT * FROM epg_programs
        WHERE endTimeMs >= :nowMs AND startTimeMs <= :windowEndMs
        ORDER BY startTimeMs ASC
    """)
    fun observeWindow(nowMs: Long, windowEndMs: Long): Flow<List<EpgProgramEntity>>

    @Query("SELECT COUNT(*) FROM epg_programs")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE endTimeMs < :beforeMs")
    suspend fun deleteExpired(beforeMs: Long)

    @Query("DELETE FROM epg_programs")
    suspend fun deleteAll()

    @Query("SELECT * FROM epg_reminders ORDER BY startTimeMs ASC")
    fun observeReminders(): Flow<List<EpgReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: EpgReminderEntity): Long

    @Query("DELETE FROM epg_reminders WHERE programId = :programId")
    suspend fun deleteReminderByProgram(programId: Long)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE mediaId = :mediaId LIMIT 1")
    fun observeByMediaId(mediaId: Long): Flow<DownloadEntity?>

    @Query("SELECT * FROM downloads WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getByMediaId(mediaId: Long): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadEntity): Long

    @Query("UPDATE downloads SET bytesDownloaded = :bytes, totalBytes = :total, status = :status, errorMessage = :error, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateProgress(id: Long, bytes: Long, total: Long, status: DownloadStatus, error: String?, updatedAt: Long)

    @Query("UPDATE downloads SET localFilePath = :path, status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun markCompleted(id: Long, path: String, status: DownloadStatus, updatedAt: Long)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun deleteAll()
}
