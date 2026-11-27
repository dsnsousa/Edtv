package com.example.downloads

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.example.R
import com.example.app.SaimoPlayApplication
import com.example.data.local.db.DownloadDao
import com.example.domain.model.DownloadStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile

@HiltWorker
class MediaDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val downloadDao: DownloadDao,
    private val okHttpClient: OkHttpClient
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val downloadId = inputData.getLong(KEY_DOWNLOAD_ID, -1L)
        if (downloadId <= 0L) return@withContext Result.failure()

        val entity = downloadDao.getById(downloadId) ?: return@withContext Result.failure()
        val offlineDir = File(applicationContext.filesDir, "offline_media").apply { mkdirs() }
        val targetFile = entity.localFilePath?.let { File(it) }
            ?: File(offlineDir, "media_${entity.mediaId}.mp4")

        val existingBytes = if (targetFile.exists()) targetFile.length() else 0L
        runCatching {
            setForeground(createForegroundInfo(downloadId.toInt(), entity.title, 0))
        }

        try {
            val requestBuilder = Request.Builder().url(entity.streamUrl)
            if (existingBytes > 0L) {
                requestBuilder.addHeader("Range", "bytes=$existingBytes-")
            }
            okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    downloadDao.updateProgress(
                        downloadId, existingBytes, entity.totalBytes,
                        DownloadStatus.FAILED, "HTTP ${response.code}", System.currentTimeMillis()
                    )
                    return@withContext Result.failure()
                }
                val isResumed = response.code == 206
                val contentLen = response.body?.contentLength() ?: -1L
                val totalBytes = if (contentLen > 0) {
                    if (isResumed) existingBytes + contentLen else contentLen
                } else entity.totalBytes

                val startOffset = if (isResumed) existingBytes else 0L
                val bodyStream = response.body?.byteStream() ?: error("Stream vazio")
                RandomAccessFile(targetFile, "rw").use { raf ->
                    raf.seek(startOffset)
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = startOffset
                    var lastReport = 0L

                    bodyStream.use { input ->
                        while (!isStopped) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            raf.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReport > 500L) {
                                lastReport = now
                                downloadDao.updateProgress(
                                    downloadId, downloaded, totalBytes,
                                    DownloadStatus.DOWNLOADING, null, now
                                )
                            }
                        }
                    }

                    if (isStopped) {
                        downloadDao.updateProgress(
                            downloadId, downloaded, totalBytes,
                            DownloadStatus.PAUSED, null, System.currentTimeMillis()
                        )
                        return@withContext Result.success()
                    }

                    downloadDao.updateProgress(
                        downloadId, downloaded, if (totalBytes > 0) totalBytes else downloaded,
                        DownloadStatus.COMPLETED, null, System.currentTimeMillis()
                    )
                    downloadDao.markCompleted(
                        downloadId, targetFile.absolutePath, DownloadStatus.COMPLETED, System.currentTimeMillis()
                    )
                }
            }
            Result.success()
        } catch (e: Exception) {
            downloadDao.updateProgress(
                downloadId,
                if (targetFile.exists()) targetFile.length() else 0L,
                entity.totalBytes,
                DownloadStatus.FAILED,
                e.message?.take(80) ?: "Falha no download",
                System.currentTimeMillis()
            )
            Result.failure()
        }
    }

    private fun createForegroundInfo(id: Int, title: String, progress: Int): ForegroundInfo {
        val notification = NotificationCompat.Builder(
            applicationContext,
            SaimoPlayApplication.CHANNEL_DOWNLOADS
        )
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Baixando para reprodução offline")
            .setContentText(title)
            .setOngoing(true)
            .setProgress(100, progress, progress == 0)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }

    companion object {
        const val KEY_DOWNLOAD_ID = "download_id"
    }
}
