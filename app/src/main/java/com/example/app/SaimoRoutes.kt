package com.example.app

import kotlinx.serialization.Serializable

sealed interface SaimoRoute {
    @Serializable data object Splash : SaimoRoute
    @Serializable data object Welcome : SaimoRoute
    @Serializable data object AddList : SaimoRoute
    @Serializable data object ImportM3u : SaimoRoute
    @Serializable data object ProviderLogin : SaimoRoute
    @Serializable data object ManageLists : SaimoRoute

    // Bottom Navigation 6 primary tabs
    @Serializable data object Home : SaimoRoute
    @Serializable data object LiveTv : SaimoRoute
    @Serializable data object Movies : SaimoRoute
    @Serializable data object Series : SaimoRoute
    @Serializable data object Favorites : SaimoRoute
    @Serializable data object Settings : SaimoRoute

    // Detail, Players, and Feature Screens
    @Serializable data class TvPlayer(val channelId: Long) : SaimoRoute
    @Serializable data object EpgGuide : SaimoRoute
    @Serializable data class MovieDetail(val movieId: Long) : SaimoRoute
    @Serializable data class SeriesDetail(val seriesName: String) : SaimoRoute
    @Serializable data class VideoPlayer(val mediaId: Long) : SaimoRoute
    @Serializable data object History : SaimoRoute
    @Serializable data object Radios : SaimoRoute
    @Serializable data object Profiles : SaimoRoute
    @Serializable data object KidsProfile : SaimoRoute
    @Serializable data object Downloads : SaimoRoute
    @Serializable data class MultiScreen(
        val primaryChannelId: Long = -1L,
        val secondaryChannelId: Long = -1L
    ) : SaimoRoute
}
