package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.PlaylistRepository
import com.example.data.repository.ProfileRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.MediaItem
import com.example.domain.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppShellState(
    val settings: AppSettings = AppSettings(),
    val activeProfile: UserProfile? = null,
    val hasPlaylists: Boolean = false,
    val isReady: Boolean = false
)

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsDataStore: SettingsDataStore,
    profileRepository: ProfileRepository,
    playlistRepository: PlaylistRepository
) : ViewModel() {

    val appState: StateFlow<AppShellState> = combine(
        settingsDataStore.settingsFlow,
        profileRepository.activeProfileFlow,
        playlistRepository.observePlaylists()
    ) { settings, profile, playlists ->
        AppShellState(
            settings = settings,
            activeProfile = profile,
            hasPlaylists = playlists.isNotEmpty(),
            isReady = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppShellState()
    )

    // Mini-bar state when user returns from Live TV player without stopping playback
    private val _miniLiveChannel = MutableStateFlow<MediaItem?>(null)
    val miniLiveChannel: StateFlow<MediaItem?> = _miniLiveChannel.asStateFlow()

    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode: StateFlow<Boolean> = _isInPipMode.asStateFlow()

    fun setMiniLiveChannel(channel: MediaItem?) {
        _miniLiveChannel.value = channel
    }

    fun setPipMode(inPip: Boolean) {
        _isInPipMode.value = inPip
    }

    init {
        viewModelScope.launch {
            profileRepository.ensureDefaultProfile()
        }
    }
}
