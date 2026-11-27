package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app.SaimoPlayApplication
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.PlaylistRepository
import com.example.domain.model.Playlist
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data class Loading(val message: String) : ImportUiState
    data class Success(val playlist: Playlist) : ImportUiState
    data class Error(val message: String) : ImportUiState
}

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    private val application: Application,
    private val playlistRepository: PlaylistRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val playlists: StateFlow<List<Playlist>> = playlistRepository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun resetImportState() {
        _importState.value = ImportUiState.Idle
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun importM3uUrl(name: String, url: String, epgUrl: String?) {
        viewModelScope.launch {
            _importState.value = ImportUiState.Loading("Baixando e analisando lista M3U...")
            playlistRepository.importM3uUrl(name, url, epgUrl)
                .onSuccess { _importState.value = ImportUiState.Success(it) }
                .onFailure { _importState.value = ImportUiState.Error(it.message ?: "Erro ao importar lista") }
        }
    }

    fun importM3uFile(name: String, uri: Uri, epgUrl: String?) {
        viewModelScope.launch {
            _importState.value = ImportUiState.Loading("Lendo arquivo M3U selecionado...")
            playlistRepository.importM3uFile(name, uri, epgUrl)
                .onSuccess { _importState.value = ImportUiState.Success(it) }
                .onFailure { _importState.value = ImportUiState.Error(it.message ?: "Erro ao ler arquivo") }
        }
    }

    fun importXtreamProvider(name: String, serverUrl: String, username: String, password: String) {
        viewModelScope.launch {
            _importState.value = ImportUiState.Loading("Autenticando no provedor e sincronizando catálogo...")
            playlistRepository.importXtreamProvider(name, serverUrl, username, password)
                .onSuccess { _importState.value = ImportUiState.Success(it) }
                .onFailure { _importState.value = ImportUiState.Error(it.message ?: "Erro de autenticação") }
        }
    }

    fun refreshPlaylist(id: Long) {
        viewModelScope.launch {
            _actionMessage.value = "Atualizando lista..."
            playlistRepository.refreshPlaylist(id)
                .onSuccess { _actionMessage.value = "Lista atualizada com sucesso." }
                .onFailure { _actionMessage.value = it.message ?: "Falha ao atualizar lista." }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _actionMessage.value = "Atualizando todas as listas ativas..."
            val synced = playlistRepository.refreshAllActive()
            _actionMessage.value = "$synced lista(s) atualizada(s)."
        }
    }

    fun renamePlaylist(id: Long, newName: String) {
        viewModelScope.launch {
            playlistRepository.renamePlaylist(id, newName)
            _actionMessage.value = "Nome da lista atualizado."
        }
    }

    fun toggleActive(id: Long, active: Boolean) {
        viewModelScope.launch {
            playlistRepository.toggleActive(id, active)
        }
    }

    fun updateEpgUrl(id: Long, epgUrl: String?) {
        viewModelScope.launch {
            playlistRepository.updateEpgUrl(id, epgUrl)
            _actionMessage.value = "URL de EPG salva."
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(id)
            _actionMessage.value = "Lista removida."
        }
    }

    fun setAutoRefresh(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAutoRefresh(enabled)
            if (enabled) SaimoPlayApplication.schedulePeriodicPlaylistSync(application)
            else SaimoPlayApplication.cancelPeriodicPlaylistSync(application)
        }
    }
}
