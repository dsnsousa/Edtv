package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.db.EpgReminderEntity
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.CatalogRepository
import com.example.data.repository.DownloadRepository
import com.example.data.repository.EpgRepository
import com.example.data.repository.HistoryMediaItem
import com.example.data.repository.ProfileRepository
import com.example.domain.model.DownloadItem
import com.example.domain.model.EpgProgram
import com.example.domain.model.MediaItem
import com.example.domain.model.MediaType
import com.example.domain.model.SeriesSummary
import com.example.domain.model.SortOption
import com.example.domain.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val epgRepository: EpgRepository,
    private val profileRepository: ProfileRepository,
    private val downloadRepository: DownloadRepository,
    settingsDataStore: SettingsDataStore
) : ViewModel() {

    val activeProfile: StateFlow<UserProfile?> = profileRepository.activeProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val liveChannels: StateFlow<List<MediaItem>> = activeProfile
        .flatMapLatest { catalogRepository.observeByType(MediaType.LIVE, it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<MediaItem>> = activeProfile
        .flatMapLatest { catalogRepository.observeByType(MediaType.MOVIE, it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesList: StateFlow<List<SeriesSummary>> = activeProfile
        .flatMapLatest { catalogRepository.observeSeriesSummaries(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<MediaItem>> = activeProfile
        .flatMapLatest { profile ->
            catalogRepository.observeFavorites(profile?.id ?: 1L, profile)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = activeProfile
        .flatMapLatest { profile -> catalogRepository.observeFavoriteIds(profile?.id ?: 1L) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val history: StateFlow<List<HistoryMediaItem>> = activeProfile
        .flatMapLatest { profile -> catalogRepository.observeHistory(profile?.id ?: 1L, profile) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedIds: StateFlow<Set<Long>> = activeProfile
        .flatMapLatest { profile -> catalogRepository.observeCompletedMediaIds(profile?.id ?: 1L) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val epgWindow: StateFlow<Map<String, List<EpgProgram>>> =
        epgRepository.observeWindow(
            nowMs = System.currentTimeMillis() - 3600_000L,
            windowEndMs = System.currentTimeMillis() + 12 * 3600_000L
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val epgReminders: StateFlow<List<EpgReminderEntity>> = epgRepository.observeReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeEpgUrl: StateFlow<String?> = combine(settingsDataStore.settingsFlow) { it[0].activeEpgUrl }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _epgStatusMessage = MutableStateFlow<String?>(null)
    val epgStatusMessage: StateFlow<String?> = _epgStatusMessage.asStateFlow()

    private val _isSyncingEpg = MutableStateFlow(false)
    val isSyncingEpg: StateFlow<Boolean> = _isSyncingEpg.asStateFlow()

    private val _downloadFeedback = MutableStateFlow<String?>(null)
    val downloadFeedback: StateFlow<String?> = _downloadFeedback.asStateFlow()

    // Movies filter state
    private val _movieSort = MutableStateFlow(SortOption.RECENT)
    val movieSort: StateFlow<SortOption> = _movieSort.asStateFlow()

    fun setMovieSort(sort: SortOption) {
        _movieSort.value = sort
    }

    fun observeMedia(mediaId: Long): Flow<MediaItem?> = catalogRepository.observeMediaById(mediaId)

    fun observeSeriesEpisodes(seriesName: String): Flow<List<MediaItem>> =
        catalogRepository.observeSeriesEpisodes(seriesName)

    fun observeDownloadForMedia(mediaId: Long): Flow<DownloadItem?> =
        downloadRepository.observeForMedia(mediaId)

    fun toggleFavorite(mediaId: Long) {
        viewModelScope.launch {
            val pid = activeProfile.value?.id ?: 1L
            val isFav = mediaId in favoriteIds.value
            catalogRepository.toggleFavorite(pid, mediaId, isFav)
        }
    }

    fun toggleEpisodeWatched(media: MediaItem, alreadyCompleted: Boolean) {
        viewModelScope.launch {
            val pid = activeProfile.value?.id ?: 1L
            if (alreadyCompleted) {
                catalogRepository.recordPlaybackProgress(pid, media.id, 0L, 0L, forceCompleted = false)
            } else {
                val dur = (media.durationMinutes ?: 45) * 60_000L
                catalogRepository.recordPlaybackProgress(pid, media.id, dur, dur, forceCompleted = true)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            val pid = activeProfile.value?.id ?: 1L
            catalogRepository.clearHistory(pid)
        }
    }

    fun importEpg(url: String) {
        viewModelScope.launch {
            _isSyncingEpg.value = true
            _epgStatusMessage.value = null
            epgRepository.importXmlTvUrl(url)
                .onSuccess { count ->
                    _epgStatusMessage.value = "Guia EPG importado: $count programas carregados."
                }
                .onFailure {
                    _epgStatusMessage.value = it.message ?: "Não foi possível carregar o guia XMLTV."
                }
            _isSyncingEpg.value = false
        }
    }

    fun toggleEpgReminder(program: EpgProgram, channelName: String) {
        viewModelScope.launch {
            val exists = epgReminders.value.any { it.programId == program.id }
            epgRepository.toggleReminder(program, channelName, exists)
            _epgStatusMessage.value = if (exists) "Lembrete removido." else "Lembrete agendado para ${program.title}."
        }
    }

    fun requestDownload(media: MediaItem) {
        viewModelScope.launch {
            downloadRepository.enqueueDownload(media)
                .onSuccess { _downloadFeedback.value = "Download iniciado em segundo plano." }
                .onFailure { _downloadFeedback.value = it.message ?: "Download não autorizado." }
        }
    }

    fun clearMessages() {
        _epgStatusMessage.value = null
        _downloadFeedback.value = null
    }
}
