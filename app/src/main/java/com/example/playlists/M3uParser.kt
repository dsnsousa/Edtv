package com.example.playlists

import com.example.data.local.db.MediaItemEntity
import com.example.domain.model.MediaType
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedPlaylistResult(
    val detectedEpgUrl: String?,
    val items: List<MediaItemEntity>
)

/**
 * Streaming M3U / M3U8 parser optimized for large playlists with low memory footprint.
 * Classifies Live TV, Movies, Series/Animes, and Radio strictly from playlist metadata and URL patterns.
 */
@Singleton
class M3uParser @Inject constructor() {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val seasonEpisodeRegex = Regex("""(?i)(.*?)[.\s_-]+[Ss](\d{1,2})[Ee](\d{1,3})""")
    private val yearRegex = Regex("""\((\d{4})\)""")

    fun parse(
        inputStream: InputStream,
        playlistId: Long,
        onBatch: ((List<MediaItemEntity>) -> Unit)? = null
    ): ParsedPlaylistResult {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 32 * 1024)
        var detectedEpgUrl: String? = null
        val collected = mutableListOf<MediaItemEntity>()
        val batchBuffer = mutableListOf<MediaItemEntity>()

        var pendingAttrs: Map<String, String> = emptyMap()
        var pendingTitle: String? = null
        var pendingGroup: String? = null
        var channelCounter = 1

        reader.use { br ->
            var line: String? = br.readLine()
            while (line != null) {
                val trimmed = line.trim()
                if (trimmed.isNotEmpty()) {
                    when {
                        trimmed.startsWith("#EXTM3U", ignoreCase = true) -> {
                            val headerAttrs = parseAttributes(trimmed)
                            detectedEpgUrl = headerAttrs["url-tvg"]
                                ?: headerAttrs["x-tvg-url"]
                                ?: headerAttrs["tvg-url"]
                        }

                        trimmed.startsWith("#EXTINF:", ignoreCase = true) -> {
                            pendingAttrs = parseAttributes(trimmed)
                            val commaIdx = trimmed.lastIndexOf(',')
                            pendingTitle = if (commaIdx >= 0 && commaIdx < trimmed.length - 1) {
                                trimmed.substring(commaIdx + 1).trim()
                            } else {
                                pendingAttrs["tvg-name"].orEmpty()
                            }
                            pendingGroup = pendingAttrs["group-title"]?.takeIf { it.isNotBlank() }
                        }

                        trimmed.startsWith("#EXTGRP:", ignoreCase = true) -> {
                            val grp = trimmed.substringAfter(":").trim()
                            if (grp.isNotBlank()) pendingGroup = grp
                        }

                        !trimmed.startsWith("#") -> {
                            if (isValidStreamUrl(trimmed)) {
                                val entity = buildEntity(
                                    playlistId = playlistId,
                                    url = trimmed,
                                    attrs = pendingAttrs,
                                    rawTitle = pendingTitle ?: trimmed.substringAfterLast('/'),
                                    groupTitle = pendingGroup ?: "Geral",
                                    fallbackChannelNo = channelCounter++
                                )
                                if (onBatch != null) {
                                    batchBuffer.add(entity)
                                    if (batchBuffer.size >= 400) {
                                        onBatch(batchBuffer.toList())
                                        batchBuffer.clear()
                                    }
                                } else {
                                    collected.add(entity)
                                }
                            }
                            pendingAttrs = emptyMap()
                            pendingTitle = null
                            pendingGroup = null
                        }
                    }
                }
                line = br.readLine()
            }
        }

        if (onBatch != null && batchBuffer.isNotEmpty()) {
            onBatch(batchBuffer.toList())
            batchBuffer.clear()
        }

        return ParsedPlaylistResult(
            detectedEpgUrl = detectedEpgUrl?.takeIf { isValidStreamUrl(it) },
            items = collected
        )
    }

    private fun parseAttributes(line: String): Map<String, String> {
        val map = HashMap<String, String>(8)
        attrRegex.findAll(line).forEach { match ->
            val key = match.groupValues[1].lowercase()
            val value = match.groupValues[2].trim()
            if (value.isNotEmpty()) map[key] = value
        }
        return map
    }

    private fun buildEntity(
        playlistId: Long,
        url: String,
        attrs: Map<String, String>,
        rawTitle: String,
        groupTitle: String,
        fallbackChannelNo: Int
    ): MediaItemEntity {
        val cleanTitle = rawTitle.ifBlank { "Canal $fallbackChannelNo" }
        val groupLower = groupTitle.lowercase()
        val urlLower = url.lowercase()
        val isRadio = attrs["radio"]?.equals("true", ignoreCase = true) == true ||
            groupLower.contains("radio") || groupLower.contains("rádio")

        val seriesMatch = seasonEpisodeRegex.find(cleanTitle)
        val isSeries = !isRadio && (
            seriesMatch != null ||
                urlLower.contains("/series/") ||
                groupLower.contains("série") || groupLower.contains("series") ||
                groupLower.contains("anime") || groupLower.contains("novela")
            )

        val isMovie = !isRadio && !isSeries && (
            urlLower.contains("/movie/") ||
                urlLower.endsWith(".mp4") || urlLower.endsWith(".mkv") ||
                urlLower.endsWith(".avi") || urlLower.endsWith(".mov") ||
                groupLower.contains("filme") || groupLower.contains("movie") ||
                groupLower.contains("vod") || groupLower.contains("cinema")
            )

        val mediaType = when {
            isRadio -> MediaType.RADIO
            isSeries -> MediaType.SERIES
            isMovie -> MediaType.MOVIE
            else -> MediaType.LIVE
        }

        val year = yearRegex.find(cleanTitle)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val parsedChNo = attrs["tvg-chno"]?.toIntOrNull()
            ?: if (mediaType == MediaType.LIVE) fallbackChannelNo else null

        val ratingText = attrs["tvg-rating"] ?: attrs["rating"]
        val numericAge = parseAgeRating(ratingText, groupLower)

        val isDirectVodFile = (mediaType == MediaType.MOVIE || mediaType == MediaType.SERIES) &&
            (urlLower.endsWith(".mp4") || urlLower.endsWith(".mkv")) &&
            attrs["allow-download"]?.equals("false", ignoreCase = true) != true &&
            attrs["drm"] == null

        val allowOffline = attrs["allow-download"]?.equals("true", ignoreCase = true) == true ||
            (isDirectVodFile && attrs["allow-download"]?.equals("true", ignoreCase = true) == true)

        return MediaItemEntity(
            playlistId = playlistId,
            externalId = attrs["tvg-id"] ?: "${playlistId}_${url.hashCode()}",
            title = cleanTitle,
            type = mediaType,
            category = groupTitle,
            logoUrl = attrs["tvg-logo"]?.takeIf { isValidStreamUrl(it) },
            backdropUrl = attrs["tvg-backdrop"]?.takeIf { isValidStreamUrl(it) },
            streamUrl = url,
            channelNumber = parsedChNo,
            tvgId = attrs["tvg-id"],
            year = year,
            genre = attrs["group-title"],
            rating = ratingText,
            ageRatingNumeric = numericAge,
            description = attrs["tvg-plot"] ?: attrs["plot"],
            seriesName = if (mediaType == MediaType.SERIES) {
                seriesMatch?.groupValues?.getOrNull(1)?.trim()?.ifBlank { cleanTitle } ?: cleanTitle
            } else null,
            seasonNumber = seriesMatch?.groupValues?.getOrNull(2)?.toIntOrNull(),
            episodeNumber = seriesMatch?.groupValues?.getOrNull(3)?.toIntOrNull(),
            isAnime = groupLower.contains("anime"),
            allowOfflineDownload = allowOffline
        )
    }

    private fun parseAgeRating(rating: String?, groupLower: String): Int? {
        if (rating != null) {
            val trimmed = rating.trim().uppercase()
            if (trimmed == "L" || trimmed == "LIVRE" || trimmed == "G" || trimmed == "TV-Y") return 0
            val digits = trimmed.filter { it.isDigit() }.toIntOrNull()
            if (digits != null) return digits
        }
        return when {
            groupLower.contains("infantil") || groupLower.contains("kids") -> 0
            groupLower.contains("adulto") || groupLower.contains("xxx") || groupLower.contains("+18") -> 18
            else -> null
        }
    }

    fun isValidStreamUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("http://") || lower.startsWith("https://")
    }
}
