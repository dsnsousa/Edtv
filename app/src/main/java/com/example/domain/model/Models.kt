package com.example.domain.model

enum class PlaylistSourceType {
    M3U_URL,
    M3U_FILE,
    XTREAM_CODES
}

enum class PlaylistSyncStatus {
    CONNECTED,
    SYNCING,
    AUTH_ERROR,
    NETWORK_ERROR,
    DISABLED
}

enum class MediaType {
    LIVE,
    MOVIE,
    SERIES,
    RADIO
}

enum class SortOption(val label: String) {
    RECENT("Adicionados recentemente"),
    ALPHABETICAL("Ordem alfabética"),
    YEAR_DESC("Ano (mais recente)"),
    RATING_DESC("Classificação")
}

enum class AspectRatioMode(val label: String) {
    FIT("Ajustar"),
    FILL("Preencher"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

enum class PlaybackQualityPref(val label: String, val maxBitrate: Int) {
    AUTO("Automática", Int.MAX_VALUE),
    HIGH("Alta (1080p+)", 12_000_000),
    MEDIUM("Média (720p)", 4_000_000),
    DATA_SAVER("Economia de dados", 1_500_000)
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    NOT_ALLOWED
}

data class Playlist(
    val id: Long = 0,
    val name: String,
    val sourceType: PlaylistSourceType,
    val sourceLabel: String, // Sanitized display label (never exposes raw credentials)
    val epgUrl: String? = null,
    val isActive: Boolean = true,
    val status: PlaylistSyncStatus = PlaylistSyncStatus.CONNECTED,
    val statusMessage: String? = null,
    val itemCount: Int = 0,
    val lastUpdatedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

data class MediaItem(
    val id: Long = 0,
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
    val rating: String? = null, // e.g., "L", "10", "12", "14", "16", "18"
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

data class SeriesSummary(
    val seriesKey: String,
    val title: String,
    val playlistId: Long,
    val category: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val year: Int?,
    val genre: String?,
    val rating: String?,
    val ageRatingNumeric: Int?,
    val description: String?,
    val isAnime: Boolean,
    val seasonCount: Int,
    val episodeCount: Int
)

data class EpgProgram(
    val id: Long = 0,
    val channelId: String,
    val title: String,
    val description: String?,
    val category: String?,
    val startTimeMs: Long,
    val endTimeMs: Long
) {
    fun progressAt(nowMs: Long): Float {
        if (endTimeMs <= startTimeMs) return 0f
        val elapsed = (nowMs - startTimeMs).coerceAtLeast(0L)
        return (elapsed.toFloat() / (endTimeMs - startTimeMs).toFloat()).coerceIn(0f, 1f)
    }

    fun isCurrent(nowMs: Long): Boolean = nowMs in startTimeMs..endTimeMs
}

data class WatchHistoryEntry(
    val mediaId: Long,
    val profileId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val watchedAt: Long
)

data class UserProfile(
    val id: Long = 0,
    val name: String,
    val avatarKey: String,
    val isKids: Boolean = false,
    val maxAgeRating: Int = 18,
    val hasPin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class DownloadItem(
    val id: Long = 0,
    val mediaId: Long,
    val title: String,
    val posterUrl: String?,
    val mediaType: MediaType,
    val streamUrl: String,
    val localFilePath: String?,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val status: DownloadStatus,
    val errorMessage: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val isSelected: Boolean
)

data class AppSettings(
    val darkTheme: Boolean = true,
    val autoRefreshEnabled: Boolean = true,
    val autoRefreshIntervalHours: Int = 12,
    val languageCode: String = "pt-BR",
    val playbackQuality: PlaybackQualityPref = PlaybackQualityPref.AUTO,
    val preferredAudioLang: String = "pt",
    val preferredSubtitleLang: String = "pt",
    val subtitlesEnabledByDefault: Boolean = false,
    val subtitleTextScale: Float = 1.0f,
    val autoLandscapePlayer: Boolean = true,
    val activeProfileId: Long = 1L,
    val activeEpgUrl: String? = null
)
