package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CatalogRepository
import com.example.data.repository.HistoryMediaItem
import com.example.data.repository.PlaylistRepository
import com.example.data.repository.ProfileRepository
import com.example.domain.model.MediaItem
import com.example.domain.model.MediaType
import com.example.domain.model.Playlist
import com.example.domain.model.SeriesSummary
import com.example.domain.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HomeUiState(
    val activeProfile: UserProfile? = null,
    val playlists: List<Playlist> = emptyList(),
    val continueWatching: List<HistoryMediaItem> = emptyList(),
    val recentChannels: List<HistoryMediaItem> = emptyList(),
    val recentMovies: List<MediaItem> = emptyList(),
    val seriesInProgress: List<SeriesSummary> = emptyList(),
    val favorites: List<MediaItem> = emptyList(),
    val categories: List<String> = emptyList(),
    val history: List<HistoryMediaItem> = emptyList(),
    val radioCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val playlistRepository: PlaylistRepository,
    profileRepository: ProfileRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = profileRepository.activeProfileFlow
        .flatMapLatest { profile ->
            val pid = profile?.id ?: 1L
            combine(
                playlistRepository.observePlaylists(),
                catalogRepository.observeContinueWatching(pid, profile),
                catalogRepository.observeRecentChannels(pid, profile),
                catalogRepository.observeRecentMovies(profile),
                catalogRepository.observeSeriesSummaries(profile),
                catalogRepository.observeFavorites(pid, profile),
                catalogRepository.observeCategories(profile),
                catalogRepository.observeHistory(pid, profile),
                catalogRepository.observeByType(MediaType.RADIO, profile)
            ) { arr ->
                @Suppress("UNCHECKED_CAST")
                val playlists = arr[0] as List<Playlist>
                @Suppress("UNCHECKED_CAST")
                val continueList = arr[1] as List<HistoryMediaItem>
                @Suppress("UNCHECKED_CAST")
                val recentCh = arr[2] as List<HistoryMediaItem>
                @Suppress("UNCHECKED_CAST")
                val recentMov = arr[3] as List<MediaItem>
                @Suppress("UNCHECKED_CAST")
                val allSeries = arr[4] as List<SeriesSummary>
                @Suppress("UNCHECKED_CAST")
                val favs = arr[5] as List<MediaItem>
                @Suppress("UNCHECKED_CAST")
                val cats = arr[6] as List<String>
                @Suppress("UNCHECKED_CAST")
                val hist = arr[7] as List<HistoryMediaItem>
                @Suppress("UNCHECKED_CAST")
                val radios = arr[8] as List<MediaItem>

                val inProgressSeriesNames = continueList
                    .filter { it.media.type == MediaType.SERIES }
                    .mapNotNull { it.media.seriesName }
                    .toSet()

                val inProgressSeries = if (inProgressSeriesNames.isNotEmpty()) {
                    allSeries.filter { it.title in inProgressSeriesNames }
                } else {
                    allSeries.take(10)
                }

                HomeUiState(
                    activeProfile = profile,
                    playlists = playlists,
                    continueWatching = continueList,
                    recentChannels = recentCh,
                    recentMovies = recentMov,
                    seriesInProgress = inProgressSeries,
                    favorites = favs,
                    categories = cats,
                    history = hist,
                    radioCount = radios.size
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HomeUiState()
        )
}
