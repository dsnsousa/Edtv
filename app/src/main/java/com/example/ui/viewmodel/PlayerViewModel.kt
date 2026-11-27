package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.CatalogRepository
import com.example.data.repository.DownloadRepository
import com.example.data.repository.EpgRepository
import com.example.data.repository.ProfileRepository
import com.example.domain.model.AspectRatioMode
import com.example.domain.model.EpgProgram
import com.example.domain.model.MediaItem
import com.example.domain.model.MediaType
import com.example.domain.model.TrackOption
import com.example.player.DualDecoderCapability
import com.example.player.SaimoPlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlayerUiState(
    val currentMedia: MediaItem? = null,
    val nextEpisode: MediaItem? = null,
    val isBuffering: Boolean = true,
    val isPlaying: Boolean = false,
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val aspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val subtitleDelayMs: Long = 0L,
    val currentEpg: EpgProgram? = null,
    val nextEpg: EpgProgram? = null,
    val showSkipIntro: Boolean = false,
    val skipIntroTargetMs: Long = 0L
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playerManager: SaimoPlayerManager,
    private val catalogRepository: CatalogRepository,
    private val profileRepository: ProfileRepository,
    private val epgRepository: EpgRepository,
    private val downloadRepository: DownloadRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private var _exoPlayer: ExoPlayer? = null
    val exoPlayer: ExoPlayer?
        get() = _exoPlayer

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    val liveChannels: StateFlow<List<MediaItem>> = catalogRepository
        .observeByType(MediaType.LIVE, null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dualDecoderCapability: DualDecoderCapability by lazy {
        playerManager.checkDualDecoderCapability()
    }

    private var progressJob: Job? = null
    private var epgJob: Job? = null

    fun loadMedia(mediaId: Long) {
        viewModelScope.launch {
            val media = catalogRepository.getMediaById(mediaId) ?: run {
                _uiState.value = _uiState.value.copy(isBuffering = false, errorMessage = "Mídia não encontrada.")
                return@launch
            }
            val settings = settingsDataStore.settingsFlow.first()
            val profile = profileRepository.activeProfileFlow.first()
            val profileId = profile?.id ?: 1L

            val player = _exoPlayer ?: playerManager.createPlayer(
                qualityPref = settings.playbackQuality,
                preferredAudioLang = settings.preferredAudioLang,
                preferredSubtitleLang = settings.preferredSubtitleLang,
                subtitlesEnabled = settings.subtitlesEnabledByDefault
            ).also { created ->
                attachListener(created)
                _exoPlayer = created
            }

            // Check if downloaded offline file exists
            val downloaded = downloadRepository.observeForMedia(mediaId).first()
            val localPath = downloaded?.localFilePath

            val savedPos = if (media.type != MediaType.LIVE) {
                catalogRepository.getSavedPositionMs(profileId, mediaId)
            } else 0L

            val nextEp = if (media.type == MediaType.SERIES && !media.seriesName.isNullOrBlank()) {
                val episodes = catalogRepository.observeSeriesEpisodes(media.seriesName).first()
                val idx = episodes.indexOfFirst { it.id == mediaId }
                if (idx >= 0 && idx + 1 < episodes.size) episodes[idx + 1] else null
            } else null

            _uiState.value = _uiState.value.copy(
                currentMedia = media,
                nextEpisode = nextEp,
                isBuffering = true,
                errorMessage = null,
                retryCount = 0
            )

            val item = playerManager.buildMediaItem(media.streamUrl, localPath)
            player.setMediaItem(item, savedPos)
            player.prepare()
            player.playWhenReady = true

            startProgressTicker(profileId, media)
            observeChannelEpg(media)
        }
    }

    private fun attachListener(player: ExoPlayer) {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                _uiState.value = _uiState.value.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = player.duration.coerceAtLeast(0L)
                )
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            }

            override fun onTracksChanged(tracks: Tracks) {
                _uiState.value = _uiState.value.copy(
                    audioTracks = playerManager.extractTracks(tracks, C.TRACK_TYPE_AUDIO),
                    subtitleTracks = playerManager.extractTracks(tracks, C.TRACK_TYPE_TEXT)
                )
            }

            override fun onPlayerError(error: PlaybackException) {
                val attempts = _uiState.value.retryCount
                if (attempts < 3) {
                    viewModelScope.launch {
                        _uiState.value = _uiState.value.copy(
                            retryCount = attempts + 1,
                            isBuffering = true,
                            errorMessage = "Reconectando ao stream (${attempts + 1}/3)..."
                        )
                        delay(1500L * (attempts + 1))
                        player.prepare()
                        player.playWhenReady = true
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        isBuffering = false,
                        errorMessage = "Falha na reprodução: ${error.errorCodeName}. Verifique sua conexão ou a URL da lista."
                    )
                }
            }
        })
    }

    private fun startProgressTicker(profileId: Long, media: MediaItem) {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            var tick = 0
            while (true) {
                val p = _exoPlayer
                if (p != null) {
                    val pos = p.currentPosition.coerceAtLeast(0L)
                    val dur = p.duration.coerceAtLeast(0L)
                    val inIntro = media.introStartMs != null && media.introEndMs != null &&
                        pos in media.introStartMs..media.introEndMs
                    _uiState.value = _uiState.value.copy(
                        positionMs = pos,
                        durationMs = dur,
                        showSkipIntro = inIntro,
                        skipIntroTargetMs = media.introEndMs ?: 0L
                    )
                    if (tick % 5 == 0) {
                        catalogRepository.recordPlaybackProgress(profileId, media.id, pos, dur)
                    }
                }
                tick++
                delay(1000L)
            }
        }
    }

    private fun observeChannelEpg(media: MediaItem) {
        epgJob?.cancel()
        val tvgId = media.tvgId ?: return
        epgJob = viewModelScope.launch {
            epgRepository.observeProgramsForChannel(tvgId, System.currentTimeMillis() - 3600_000L)
                .collect { programs ->
                    val now = System.currentTimeMillis()
                    val current = programs.firstOrNull { it.isCurrent(now) }
                    val next = programs.firstOrNull { it.startTimeMs > now }
                    _uiState.value = _uiState.value.copy(currentEpg = current, nextEpg = next)
                }
        }
    }

    fun togglePlayPause() {
        val p = _exoPlayer ?: return
        if (p.isPlaying) p.pause() else p.play()
    }

    fun seekBy(deltaMs: Long) {
        val p = _exoPlayer ?: return
        val dur = p.duration.coerceAtLeast(0L)
        val target = (p.currentPosition + deltaMs).coerceIn(0L, if (dur > 0) dur else Long.MAX_VALUE)
        p.seekTo(target)
    }

    fun seekTo(positionMs: Long) {
        _exoPlayer?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun skipIntro() {
        val target = _uiState.value.skipIntroTargetMs
        if (target > 0L) seekTo(target)
    }

    fun setSpeed(speed: Float) {
        val p = _exoPlayer ?: return
        playerManager.setPlaybackSpeed(p, speed)
        _uiState.value = _uiState.value.copy(playbackSpeed = speed)
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        _uiState.value = _uiState.value.copy(aspectRatio = mode)
    }

    fun selectAudioTrack(option: TrackOption) {
        val p = _exoPlayer ?: return
        playerManager.selectTrack(p, C.TRACK_TYPE_AUDIO, option)
    }

    fun selectSubtitleTrack(option: TrackOption?) {
        val p = _exoPlayer ?: return
        playerManager.selectTrack(p, C.TRACK_TYPE_TEXT, option)
    }

    fun adjustSubtitleDelay(deltaMs: Long) {
        val updated = (_uiState.value.subtitleDelayMs + deltaMs).coerceIn(-10_000L, 10_000L)
        _uiState.value = _uiState.value.copy(subtitleDelayMs = updated)
    }

    fun retryPlayback() {
        val media = _uiState.value.currentMedia ?: return
        _uiState.value = _uiState.value.copy(retryCount = 0, errorMessage = null, isBuffering = true)
        loadMedia(media.id)
    }

    fun saveProgressAndRelease(keepAlive: Boolean = false) {
        progressJob?.cancel()
        val p = _exoPlayer ?: return
        val media = _uiState.value.currentMedia
        if (media != null) {
            val pos = p.currentPosition.coerceAtLeast(0L)
            val dur = p.duration.coerceAtLeast(0L)
            viewModelScope.launch {
                val pid = profileRepository.activeProfileFlow.first()?.id ?: 1L
                catalogRepository.recordPlaybackProgress(pid, media.id, pos, dur)
            }
        }
        if (!keepAlive) {
            p.release()
            _exoPlayer = null
        }
    }

    override fun onCleared() {
        progressJob?.cancel()
        epgJob?.cancel()
        _exoPlayer?.release()
        _exoPlayer = null
        super.onCleared()
    }
}
