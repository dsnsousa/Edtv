package com.example.data.repository

import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.db.EpgDao
import com.example.data.local.db.EpgProgramEntity
import com.example.data.local.db.EpgReminderEntity
import com.example.data.local.prefs.SettingsDataStore
import com.example.domain.model.EpgProgram
import com.example.epg.EpgReminderWorker
import com.example.epg.XmlTvParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EpgRepository @Inject constructor(
    private val epgDao: EpgDao,
    private val xmlTvParser: XmlTvParser,
    private val okHttpClient: OkHttpClient,
    private val settingsDataStore: SettingsDataStore,
    private val workManager: WorkManager
) {
    fun observeProgramsForChannel(channelId: String, fromMs: Long): Flow<List<EpgProgram>> =
        epgDao.observeChannelPrograms(channelId, fromMs).map { list -> list.map { it.toDomain() } }

    fun observeWindow(nowMs: Long, windowEndMs: Long): Flow<Map<String, List<EpgProgram>>> =
        epgDao.observeWindow(nowMs, windowEndMs).map { list ->
            list.map { it.toDomain() }.groupBy { it.channelId }
        }

    fun observeCount(): Flow<Int> = epgDao.observeCount()

    fun observeReminders(): Flow<List<EpgReminderEntity>> = epgDao.observeReminders()

    suspend fun importXmlTvUrl(url: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = url.trim()
            require(clean.startsWith("http://", true) || clean.startsWith("https://", true)) {
                "URL do guia EPG inválida."
            }
            val request = Request.Builder().url(clean).build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Erro ao baixar EPG: HTTP ${response.code}")
                val body = response.body ?: error("Guia EPG vazio")
                epgDao.deleteAll()
                val count = body.byteStream().use { stream ->
                    xmlTvParser.parse(stream) { batch ->
                        kotlinx.coroutines.runBlocking { epgDao.insertAll(batch) }
                    }
                }
                settingsDataStore.setActiveEpgUrl(clean)
                epgDao.deleteExpired(System.currentTimeMillis() - 6 * 3600_000L)
                count
            }
        }
    }

    suspend fun toggleReminder(
        program: EpgProgram,
        channelName: String,
        alreadyScheduled: Boolean
    ) {
        if (alreadyScheduled) {
            epgDao.deleteReminderByProgram(program.id)
            workManager.cancelUniqueWork("epg_rem_${program.id}")
        } else {
            epgDao.insertReminder(
                EpgReminderEntity(
                    programId = program.id,
                    channelId = program.channelId,
                    channelName = channelName,
                    programTitle = program.title,
                    startTimeMs = program.startTimeMs
                )
            )
            val delayMs = (program.startTimeMs - System.currentTimeMillis()).coerceAtLeast(1000L)
            val input = Data.Builder()
                .putString(EpgReminderWorker.KEY_CHANNEL, channelName)
                .putString(EpgReminderWorker.KEY_TITLE, program.title)
                .putLong(EpgReminderWorker.KEY_PROGRAM_ID, program.id)
                .build()
            val req = OneTimeWorkRequestBuilder<EpgReminderWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(input)
                .build()
            workManager.enqueueUniqueWork("epg_rem_${program.id}", ExistingWorkPolicy.REPLACE, req)
        }
    }

    private fun EpgProgramEntity.toDomain() = EpgProgram(
        id = id,
        channelId = channelId,
        title = title,
        description = description,
        category = category,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs
    )
}
