package com.example.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.PlaybackQualityPref
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.saimoDataStore: DataStore<Preferences> by preferencesDataStore(name = "saimoplay_prefs")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val AUTO_REFRESH = booleanPreferencesKey("auto_refresh_enabled")
        val AUTO_REFRESH_HOURS = intPreferencesKey("auto_refresh_hours")
        val LANGUAGE = stringPreferencesKey("language_code")
        val PLAYBACK_QUALITY = stringPreferencesKey("playback_quality")
        val AUDIO_LANG = stringPreferencesKey("preferred_audio_lang")
        val SUBTITLE_LANG = stringPreferencesKey("preferred_subtitle_lang")
        val SUBTITLES_DEFAULT = booleanPreferencesKey("subtitles_enabled_default")
        val SUBTITLE_SCALE = floatPreferencesKey("subtitle_text_scale")
        val AUTO_LANDSCAPE = booleanPreferencesKey("auto_landscape_player")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val ACTIVE_EPG_URL = stringPreferencesKey("active_epg_url")
    }

    val settingsFlow: Flow<AppSettings> = context.saimoDataStore.data.map { prefs ->
        AppSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            autoRefreshEnabled = prefs[Keys.AUTO_REFRESH] ?: true,
            autoRefreshIntervalHours = prefs[Keys.AUTO_REFRESH_HOURS] ?: 12,
            languageCode = prefs[Keys.LANGUAGE] ?: "pt-BR",
            playbackQuality = prefs[Keys.PLAYBACK_QUALITY]?.let { name ->
                PlaybackQualityPref.entries.firstOrNull { it.name == name }
            } ?: PlaybackQualityPref.AUTO,
            preferredAudioLang = prefs[Keys.AUDIO_LANG] ?: "pt",
            preferredSubtitleLang = prefs[Keys.SUBTITLE_LANG] ?: "pt",
            subtitlesEnabledByDefault = prefs[Keys.SUBTITLES_DEFAULT] ?: false,
            subtitleTextScale = prefs[Keys.SUBTITLE_SCALE] ?: 1.0f,
            autoLandscapePlayer = prefs[Keys.AUTO_LANDSCAPE] ?: true,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: 1L,
            activeEpgUrl = prefs[Keys.ACTIVE_EPG_URL]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.saimoDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setAutoRefresh(enabled: Boolean) {
        context.saimoDataStore.edit { it[Keys.AUTO_REFRESH] = enabled }
    }

    suspend fun setLanguage(code: String) {
        context.saimoDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setPlaybackQuality(pref: PlaybackQualityPref) {
        context.saimoDataStore.edit { it[Keys.PLAYBACK_QUALITY] = pref.name }
    }

    suspend fun setPreferredAudioLang(lang: String) {
        context.saimoDataStore.edit { it[Keys.AUDIO_LANG] = lang }
    }

    suspend fun setPreferredSubtitleLang(lang: String) {
        context.saimoDataStore.edit { it[Keys.SUBTITLE_LANG] = lang }
    }

    suspend fun setSubtitlesDefault(enabled: Boolean) {
        context.saimoDataStore.edit { it[Keys.SUBTITLES_DEFAULT] = enabled }
    }

    suspend fun setSubtitleScale(scale: Float) {
        context.saimoDataStore.edit { it[Keys.SUBTITLE_SCALE] = scale }
    }

    suspend fun setAutoLandscape(enabled: Boolean) {
        context.saimoDataStore.edit { it[Keys.AUTO_LANDSCAPE] = enabled }
    }

    suspend fun setActiveProfileId(profileId: Long) {
        context.saimoDataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun setActiveEpgUrl(url: String?) {
        context.saimoDataStore.edit {
            if (url.isNullOrBlank()) it.remove(Keys.ACTIVE_EPG_URL)
            else it[Keys.ACTIVE_EPG_URL] = url
        }
    }

    suspend fun clearAll() {
        context.saimoDataStore.edit { it.clear() }
    }
}
