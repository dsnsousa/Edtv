package com.example.data.repository

import com.example.data.local.db.FavoriteDao
import com.example.data.local.db.FavoriteEntity
import com.example.data.local.db.HistoryDao
import com.example.data.local.db.MediaDao
import com.example.data.local.db.MediaItemEntity
import com.example.data.local.db.MediaWithHistoryRow
import com.example.data.local.db.WatchHistoryEntity
import com.example.domain.model.MediaItem
import com.example.domain.model.MediaType
import com.example.domain.model.SeriesSummary
import com.example.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class HistoryMediaItem(
    val media: MediaItem,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val watchedAt: Long
)

@Singleton
class CatalogRepository @Inject constructor(
    private val mediaDao: MediaDao,
    private val favoriteDao: FavoriteDao,
    private val historyDao: HistoryDao
) {

    fun observeByType(type: MediaType, profile: UserProfile?): Flow<List<MediaItem>> =
        mediaDao.observeActiveByType(type).map { entities ->
            entities.map { it.toDomain() }.filterForProfile(profile)
        }

    fun observeRecentMovies(profile: UserProfile?): Flow<List<MediaItem>> =
        mediaDao.observeRecentByType(MediaType.MOVIE, 24).map { entities ->
            entities.map { it.toDomain() }.filterForProfile(profile)
        }

    fun observeCategories(profile: UserProfile?): Flow<List<String>> =
        mediaDao.observeActiveCategories().map { cats ->
            if (profile?.isKids == true) {
                cats.filterNot { isAdultCategory(it) }
            } else cats
        }

    fun observeSeriesSummaries(profile: UserProfile?): Flow<List<SeriesSummary>> =
        mediaDao.observeActiveByType(MediaType.SERIES).map { entities ->
            entities.map { it.toDomain() }
                .filterForProfile(profile)
                .groupBy { it.seriesName ?: it.title }
                .map { (seriesTitle, episodes) ->
                    val first = episodes.first()
                    SeriesSummary(
                        seriesKey = seriesTitle,
                        title = seriesTitle,
                        playlistId = first.playlistId,
                        category = first.category,
                        posterUrl = episodes.firstOrNull { it.logoUrl != null }?.logoUrl,
                        backdropUrl = episodes.firstOrNull { it.backdropUrl != null }?.backdropUrl,
                        year = first.year,
                        genre = first.genre,
                        rating = first.rating,
                        ageRatingNumeric = first.ageRatingNumeric,
                        description = episodes.firstOrNull { !it.description.isNullOrBlank() }?.description,
                        isAnime = episodes.any { it.isAnime },
                        seasonCount = episodes.mapNotNull { it.seasonNumber }.distinct().size.coerceAtLeast(1),
                        episodeCount = episodes.size
                    )
                }
                .sortedBy { it.title }
        }

    fun observeSeriesEpisodes(seriesName: String): Flow<List<MediaItem>> =
        mediaDao.observeSeriesEpisodes(seriesName).map { list -> list.map { it.toDomain() } }

    fun observeMediaById(id: Long): Flow<MediaItem?> =
        mediaDao.observeById(id).map { it?.toDomain() }

    suspend fun getMediaById(id: Long): MediaItem? =
        mediaDao.getById(id)?.toDomain()

    fun search(query: String, profile: UserProfile?): Flow<List<MediaItem>> =
        mediaDao.searchActive(query).map { list ->
            list.map { it.toDomain() }.filterForProfile(profile)
        }

    fun observeFavorites(profileId: Long, profile: UserProfile?): Flow<List<MediaItem>> =
        favoriteDao.observeFavorites(profileId).map { list ->
            list.map { it.toDomain() }.filterForProfile(profile)
        }

    fun observeFavoriteIds(profileId: Long): Flow<Set<Long>> =
        favoriteDao.observeFavoriteIds(profileId).map { it.toSet() }

    fun observeIsFavorite(profileId: Long, mediaId: Long): Flow<Boolean> =
        favoriteDao.observeIsFavorite(profileId, mediaId)

    suspend fun toggleFavorite(profileId: Long, mediaId: Long, currentlyFavorite: Boolean) {
        if (currentlyFavorite) favoriteDao.remove(profileId, mediaId)
        else favoriteDao.insert(FavoriteEntity(profileId = profileId, mediaId = mediaId))
    }

    fun observeContinueWatching(profileId: Long, profile: UserProfile?): Flow<List<HistoryMediaItem>> =
        historyDao.observeContinueWatching(profileId).map { rows ->
            rows.map { it.toDomain() }.filter { isAllowedForProfile(it.media, profile) }
        }

    fun observeRecentChannels(profileId: Long, profile: UserProfile?): Flow<List<HistoryMediaItem>> =
        historyDao.observeRecentChannels(profileId).map { rows ->
            rows.map { it.toDomain() }.filter { isAllowedForProfile(it.media, profile) }
        }

    fun observeHistory(profileId: Long, profile: UserProfile?): Flow<List<HistoryMediaItem>> =
        historyDao.observeHistory(profileId).map { rows ->
            rows.map { it.toDomain() }.filter { isAllowedForProfile(it.media, profile) }
        }

    fun observeCompletedMediaIds(profileId: Long): Flow<Set<Long>> =
        historyDao.observeCompletedMediaIds(profileId).map { it.toSet() }

    suspend fun getSavedPositionMs(profileId: Long, mediaId: Long): Long =
        historyDao.getProgress(profileId, mediaId)?.positionMs ?: 0L

    suspend fun recordPlaybackProgress(
        profileId: Long,
        mediaId: Long,
        positionMs: Long,
        durationMs: Long,
        forceCompleted: Boolean = false
    ) {
        val completed = forceCompleted || (durationMs > 30_000L && positionMs >= (durationMs * 0.92).toLong())
        historyDao.upsert(
            WatchHistoryEntity(
                profileId = profileId,
                mediaId = mediaId,
                positionMs = if (completed) 0L else positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(0L),
                completed = completed,
                watchedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearHistory(profileId: Long) = historyDao.clearForProfile(profileId)

    private fun List<MediaItem>.filterForProfile(profile: UserProfile?): List<MediaItem> =
        if (profile?.isKids == true) filter { isAllowedForProfile(it, profile) } else this

    private fun isAllowedForProfile(item: MediaItem, profile: UserProfile?): Boolean {
        if (profile == null || !profile.isKids) return true
        if (isAdultCategory(item.category) || isAdultCategory(item.title)) return false
        val age = item.ageRatingNumeric
        return age == null || age <= profile.maxAgeRating
    }

    private fun isAdultCategory(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("adult") || lower.contains("xxx") ||
            lower.contains("+18") || lower.contains("erótic") || lower.contains("porn")
    }

    private fun MediaItemEntity.toDomain() = MediaItem(
        id = id,
        playlistId = playlistId,
        externalId = externalId,
        title = title,
        type = type,
        category = category,
        logoUrl = logoUrl,
        backdropUrl = backdropUrl,
        streamUrl = streamUrl,
        channelNumber = channelNumber,
        tvgId = tvgId,
        year = year,
        genre = genre,
        rating = rating,
        ageRatingNumeric = ageRatingNumeric,
        description = description,
        durationMinutes = durationMinutes,
        seriesName = seriesName,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        introStartMs = introStartMs,
        introEndMs = introEndMs,
        recapStartMs = recapStartMs,
        recapEndMs = recapEndMs,
        isAnime = isAnime,
        allowOfflineDownload = allowOfflineDownload,
        addedAt = addedAt
    )

    private fun MediaWithHistoryRow.toDomain() = HistoryMediaItem(
        media = media.toDomain(),
        positionMs = positionMs,
        durationMs = durationMs,
        completed = completed,
        watchedAt = watchedAt
    )
}
