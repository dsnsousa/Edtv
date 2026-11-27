package com.example.playlists

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.EpgRepository
import com.example.data.repository.PlaylistRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class PlaylistSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val playlistRepository: PlaylistRepository,
    private val epgRepository: EpgRepository,
    private val settingsDataStore: SettingsDataStore
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val settings = settingsDataStore.settingsFlow.first()
            if (!settings.autoRefreshEnabled) return Result.success()
            playlistRepository.refreshAllActive()
            settings.activeEpgUrl?.let { epgUrl ->
                epgRepository.importXmlTvUrl(epgUrl)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
