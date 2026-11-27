package com.example.ui.viewmodel

import android.app.Application
import android.content.ComponentName
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.repository.CatalogRepository
import com.example.data.repository.ProfileRepository
import com.example.domain.model.MediaItem
import com.example.domain.model.MediaType
import com.example.player.RadioPlaybackService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RadiosViewModel @Inject constructor(
    private val application: Application,
    private val catalogRepository: CatalogRepository,
    profileRepository: ProfileRepository
) : ViewModel() {

    val activeProfile = profileRepository.activeProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val radios: StateFlow<List<MediaItem>> = activeProfile
        .flatMapLatest { catalogRepository.observeByType(MediaType.RADIO, it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<Long>> = activeProfile
        .flatMapLatest { catalogRepository.observeFavoriteIds(it?.id ?: 1L) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _currentRadio = MutableStateFlow<MediaItem?>(null)
    val currentRadio: StateFlow<MediaItem?> = _currentRadio.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _volume = MutableStateFlow(1.0f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    init {
        connectSession()
    }

    private fun connectSession() {
        val token = SessionToken(application, ComponentName(application, RadioPlaybackService::class.java))
        val future = MediaController.Builder(application, token).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val ctrl = future.get()
                controller = ctrl
                ctrl.volume = _volume.value
                ctrl.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                    }
                })
            }
        }, MoreExecutors.directExecutor())
    }

    fun playRadio(radio: MediaItem) {
        _currentRadio.value = radio
        val ctrl = controller
        if (ctrl == null) {
            connectSession()
            return
        }
        val mediaItem = RadioPlaybackService.buildRadioMediaItem(
            title = radio.title,
            category = radio.category,
            streamUrl = radio.streamUrl,
            artworkUrl = radio.logoUrl
        )
        ctrl.setMediaItem(mediaItem)
        ctrl.prepare()
        ctrl.play()
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        if (ctrl.isPlaying) ctrl.pause() else ctrl.play()
    }

    fun setVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _volume.value = clamped
        controller?.volume = clamped
    }

    fun toggleFavorite(mediaId: Long) {
        viewModelScope.launch {
            val pid = activeProfile.value?.id ?: 1L
            val isFav = mediaId in favoriteIds.value
            catalogRepository.toggleFavorite(pid, mediaId, isFav)
        }
    }

    override fun onCleared() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
