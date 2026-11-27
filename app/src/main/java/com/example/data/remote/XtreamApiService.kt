package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

@JsonClass(generateAdapter = true)
data class XtreamAuthResponse(
    @Json(name = "user_info") val userInfo: XtreamUserInfo? = null,
    @Json(name = "server_info") val serverInfo: XtreamServerInfo? = null
)

@JsonClass(generateAdapter = true)
data class XtreamUserInfo(
    val username: String? = null,
    val status: String? = null,
    val auth: Int? = null,
    @Json(name = "exp_date") val expDate: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamServerInfo(
    val url: String? = null,
    val port: String? = null,
    @Json(name = "server_protocol") val protocol: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamCategoryDto(
    @Json(name = "category_id") val categoryId: String? = null,
    @Json(name = "category_name") val categoryName: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamLiveStreamDto(
    @Json(name = "num") val num: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "stream_type") val streamType: String? = null,
    @Json(name = "stream_id") val streamId: Int? = null,
    @Json(name = "stream_icon") val streamIcon: String? = null,
    @Json(name = "epg_channel_id") val epgChannelId: String? = null,
    @Json(name = "category_id") val categoryId: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamVodStreamDto(
    @Json(name = "stream_id") val streamId: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "stream_icon") val streamIcon: String? = null,
    @Json(name = "rating") val rating: String? = null,
    @Json(name = "category_id") val categoryId: String? = null,
    @Json(name = "container_extension") val containerExtension: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamSeriesDto(
    @Json(name = "series_id") val seriesId: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "cover") val cover: String? = null,
    @Json(name = "plot") val plot: String? = null,
    @Json(name = "genre") val genre: String? = null,
    @Json(name = "releaseDate") val releaseDate: String? = null,
    @Json(name = "rating") val rating: String? = null,
    @Json(name = "category_id") val categoryId: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamSeriesInfoResponse(
    val episodes: Map<String, List<XtreamEpisodeDto>>? = null
)

@JsonClass(generateAdapter = true)
data class XtreamEpisodeDto(
    val id: String? = null,
    @Json(name = "episode_num") val episodeNum: Int? = null,
    val title: String? = null,
    @Json(name = "container_extension") val containerExtension: String? = null,
    val info: XtreamEpisodeInfoDto? = null
)

@JsonClass(generateAdapter = true)
data class XtreamEpisodeInfoDto(
    val plot: String? = null,
    @Json(name = "duration_secs") val durationSecs: Int? = null,
    @Json(name = "movie_image") val movieImage: String? = null
)

interface XtreamApiService {
    @GET
    suspend fun authenticate(
        @Url endpoint: String,
        @Query("username") username: String,
        @Query("password") password: String
    ): XtreamAuthResponse

    @GET
    suspend fun getCategories(
        @Url endpoint: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String
    ): List<XtreamCategoryDto>

    @GET
    suspend fun getLiveStreams(
        @Url endpoint: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_live_streams"
    ): List<XtreamLiveStreamDto>

    @GET
    suspend fun getVodStreams(
        @Url endpoint: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_vod_streams"
    ): List<XtreamVodStreamDto>

    @GET
    suspend fun getSeries(
        @Url endpoint: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_series"
    ): List<XtreamSeriesDto>

    @GET
    suspend fun getSeriesInfo(
        @Url endpoint: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_series_info",
        @Query("series_id") seriesId: Int
    ): XtreamSeriesInfoResponse
}
