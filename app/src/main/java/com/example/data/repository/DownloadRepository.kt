package com.example.data.repository

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.db.DownloadDao
import com.example.data.local.db.DownloadEntity
import com.example.domain.model.DownloadItem
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaItem
import com.example.domain.model.MediaType
import com.example.downloads.MediaDownloadWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadDao: DownloadDao,
    private val workManager: WorkManager
) {
    fun observeDownloads(): Flow<List<DownloadItem>> =
        downloadDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeForMedia(mediaId: Long): Flow<DownloadItem?> =
        downloadDao.observeByMediaId(mediaId).map { it?.toDomain() }

    /**
     * Strictly allows downloads only when the media source explicitly permits offline storage
     * and is not a live stream or protected manifest.
     */
    suspend fun enqueueDownload(media: MediaItem): Result<Unit> = runCatching {
        if (media.type == MediaType.LIVE || media.type == MediaType.RADIO) {
            error("Transmissões ao vivo não permitem download offline.")
        }
        if (!media.allowOfflineDownload) {
            error("A origem deste conteúdo não autoriza armazenamento offline.")
        }
        val lowerUrl = media.streamUrl.lowercase()
        if (lowerUrl.contains(".m3u8") || lowerUrl.contains(".mpd")) {
            error("Streams segmentados ou protegidos não são elegíveis para download direto.")
        }

        val existing = downloadDao.getByMediaId(media.id)
        val downloadId = downloadDao.upsert(
            DownloadEntity(
                id = existing?.id ?: 0L,
                mediaId = media.id,
                title = media.title,
                posterUrl = media.logoUrl,
                mediaType = media.type,
                streamUrl = media.streamUrl,
                localFilePath = existing?.localFilePath,
                bytesDownloaded = existing?.bytesDownloaded ?: 0L,
                totalBytes = existing?.totalBytes ?: 0L,
                status = DownloadStatus.QUEUED,
                errorMessage = null,
                updatedAt = System.currentTimeMillis()
            )
        )

        enqueueWorker(downloadId)
    }

    suspend fun pauseDownload(downloadId: Long) {
        workManager.cancelUniqueWork("dl_$downloadId")
        val item = downloadDao.getById(downloadId) ?: return
        downloadDao.updateProgress(
            id = downloadId,
            bytes = item.bytesDownloaded,
            total = item.totalBytes,
            status = DownloadStatus.PAUSED,
            error = null,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun resumeDownload(downloadId: Long) {
        val item = downloadDao.getById(downloadId) ?: return
        downloadDao.updateProgress(
            id = downloadId,
            bytes = item.bytesDownloaded,
            total = item.totalBytes,
            status = DownloadStatus.QUEUED,
            error = null,
            updatedAt = System.currentTimeMillis()
        )
        enqueueWorker(downloadId)
    }

    suspend fun deleteDownload(downloadId: Long) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork("dl_$downloadId")
        val item = downloadDao.getById(downloadId)
        item?.localFilePath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
        }
        downloadDao.deleteById(downloadId)
    }

    suspend fun calculateUsedBytes(): Long = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "offline_media")
        if (!dir.exists()) return@withContext 0L
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun enqueueWorker(downloadId: Long) {
        val input = Data.Builder()
            .putLong(MediaDownloadWorker.KEY_DOWNLOAD_ID, downloadId)
            .build()
        val request = OneTimeWorkRequestBuilder<MediaDownloadWorker>()
            .setInputData(input)
            .build()
        workManager.enqueueUniqueWork("dl_$downloadId", ExistingWorkPolicy.REPLACE, request)
    }

    private fun DownloadEntity.toDomain() = DownloadItem(
        id = id,
        mediaId = mediaId,
        title = title,
        posterUrl = posterUrl,
        mediaType = mediaType,
        streamUrl = streamUrl,
        localFilePath = localFilePath,
        bytesDownloaded = bytesDownloaded,
        totalBytes = totalBytes,
        status = status,
        errorMessage = errorMessage,
        updatedAt = updatedAt
    )
}
