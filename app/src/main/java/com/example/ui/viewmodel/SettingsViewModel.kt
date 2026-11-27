package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.app.SaimoPlayApplication
import com.example.data.local.db.SaimoDatabase
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.ProfileRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.PlaybackQualityPref
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val application: Application,
    private val settingsDataStore: SettingsDataStore,
    private val database: SaimoDatabase,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setDarkTheme(enabled) }
    }

    fun setAutoRefresh(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAutoRefresh(enabled)
            if (enabled) SaimoPlayApplication.schedulePeriodicPlaylistSync(application)
            else SaimoPlayApplication.cancelPeriodicPlaylistSync(application)
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { settingsDataStore.setLanguage(code) }
    }

    fun setPlaybackQuality(pref: PlaybackQualityPref) {
        viewModelScope.launch { settingsDataStore.setPlaybackQuality(pref) }
    }

    fun setAudioLang(lang: String) {
        viewModelScope.launch { settingsDataStore.setPreferredAudioLang(lang) }
    }

    fun setSubtitleLang(lang: String) {
        viewModelScope.launch { settingsDataStore.setPreferredSubtitleLang(lang) }
    }

    fun setSubtitlesDefault(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setSubtitlesDefault(enabled) }
    }

    fun setSubtitleScale(scale: Float) {
        viewModelScope.launch { settingsDataStore.setSubtitleScale(scale) }
    }

    fun setAutoLandscape(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setAutoLandscape(enabled) }
    }

    fun clearCache() {
        viewModelScope.launch {
            val freedMb = withContext(Dispatchers.IO) {
                val cacheDir = application.cacheDir
                val before = dirSize(cacheDir)
                cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                before / (1024f * 1024f)
            }
            _feedback.value = "Cache limpo (${String.format("%.1f", freedMb)} MB liberados)."
        }
    }

    fun deleteAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.clearAllTables()
                File(application.filesDir, "playlists").deleteRecursively()
                File(application.filesDir, "offline_media").deleteRecursively()
                application.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                settingsDataStore.clearAll()
                profileRepository.ensureDefaultProfile()
            }
            _feedback.value = "Todos os dados locais foram excluídos."
            onDone()
        }
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
