package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.db.MediaDao
import com.example.data.local.db.MediaItemEntity
import com.example.data.local.db.PlaylistDao
import com.example.data.local.db.PlaylistEntity
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.remote.XtreamApiService
import com.example.data.security.CredentialCryptoManager
import com.example.domain.model.MediaType
import com.example.domain.model.Playlist
import com.example.domain.model.PlaylistSourceType
import com.example.domain.model.PlaylistSyncStatus
import com.example.playlists.M3uParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaylistRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playlistDao: PlaylistDao,
    private val mediaDao: MediaDao,
    private val m3uParser: M3uParser,
    private val okHttpClient: OkHttpClient,
    private val xtreamApi: XtreamApiService,
    private val crypto: CredentialCryptoManager,
    private val settingsDataStore: SettingsDataStore
) {
    companion object {
        const val MAX_PLAYLISTS = 10
    }

    fun observePlaylists(): Flow<List<Playlist>> =
        playlistDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getPlaylistCount(): Int = playlistDao.count()

    suspend fun importM3uUrl(
        name: String,
        url: String,
        epgUrl: String?
    ): Result<Playlist> = withContext(Dispatchers.IO) {
        runCatching {
            checkLimit()
            val cleanUrl = url.trim()
            require(m3uParser.isValidStreamUrl(cleanUrl)) {
                "Informe uma URL válida iniciada por http:// ou https://"
            }
            val cleanEpg = epgUrl?.trim()?.takeIf { m3uParser.isValidStreamUrl(it) }
            val safeLabel = sanitizeUrlLabel(cleanUrl)

            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = name.trim().ifBlank { "Lista M3U" },
                    sourceType = PlaylistSourceType.M3U_URL,
                    encryptedSourceData = crypto.encrypt(cleanUrl),
                    sourceLabel = safeLabel,
                    epgUrl = cleanEpg,
                    status = PlaylistSyncStatus.SYNCING
                )
            )

            try {
                val (count, detectedEpg) = downloadAndParseM3u(cleanUrl, playlistId)
                val finalEpg = cleanEpg ?: detectedEpg
                if (finalEpg != null) {
                    playlistDao.updateEpgUrl(playlistId, finalEpg)
                    settingsDataStore.setActiveEpgUrl(finalEpg)
                }
                playlistDao.updateSyncResult(
                    id = playlistId,
                    status = PlaylistSyncStatus.CONNECTED,
                    message = "Importado com sucesso",
                    count = count,
                    updatedAt = System.currentTimeMillis()
                )
                playlistDao.getById(playlistId)!!.toDomain()
            } catch (e: Exception) {
                playlistDao.deleteById(playlistId)
                throw IllegalStateException("Não foi possível baixar ou interpretar a lista: ${e.message ?: "erro de rede"}")
            }
        }
    }

    suspend fun importM3uFile(
        name: String,
        uri: Uri,
        epgUrl: String?
    ): Result<Playlist> = withContext(Dispatchers.IO) {
        runCatching {
            checkLimit()
            val cleanEpg = epgUrl?.trim()?.takeIf { m3uParser.isValidStreamUrl(it) }

            // Store private local copy so manual/periodic refresh works even if SAF permission expires
            val localDir = File(context.filesDir, "playlists").apply { mkdirs() }
            val tempFile = File(localDir, "pl_${System.currentTimeMillis()}.m3u")
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Não foi possível abrir o arquivo selecionado.")

            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = name.trim().ifBlank { "Arquivo M3U" },
                    sourceType = PlaylistSourceType.M3U_FILE,
                    encryptedSourceData = crypto.encrypt(tempFile.absolutePath),
                    sourceLabel = "Arquivo local (.m3u)",
                    epgUrl = cleanEpg,
                    status = PlaylistSyncStatus.SYNCING
                )
            )

            try {
                var count = 0
                val result = tempFile.inputStream().use { stream ->
                    m3uParser.parse(stream, playlistId) { batch ->
                        count += batch.size
                        kotlinx.coroutines.runBlocking { mediaDao.insertAll(batch) }
                    }
                }
                if (count == 0) error("Nenhum canal ou mídia válida encontrada no arquivo.")
                val finalEpg = cleanEpg ?: result.detectedEpgUrl
                if (finalEpg != null) {
                    playlistDao.updateEpgUrl(playlistId, finalEpg)
                    settingsDataStore.setActiveEpgUrl(finalEpg)
                }
                playlistDao.updateSyncResult(
                    id = playlistId,
                    status = PlaylistSyncStatus.CONNECTED,
                    message = "Arquivo importado",
                    count = count,
                    updatedAt = System.currentTimeMillis()
                )
                playlistDao.getById(playlistId)!!.toDomain()
            } catch (e: Exception) {
                playlistDao.deleteById(playlistId)
                tempFile.delete()
                throw e
            }
        }
    }

    suspend fun importXtreamProvider(
        name: String,
        serverUrl: String,
        username: String,
        password: String
    ): Result<Playlist> = withContext(Dispatchers.IO) {
        runCatching {
            checkLimit()
            val normalizedBase = normalizeServerBase(serverUrl)
            require(m3uParser.isValidStreamUrl(normalizedBase)) {
                "Endereço do servidor inválido. Use http:// ou https://"
            }
            require(username.isNotBlank() && password.isNotBlank()) {
                "Usuário e senha são obrigatórios."
            }

            val apiEndpoint = "$normalizedBase/player_api.php"
            val auth = xtreamApi.authenticate(apiEndpoint, username.trim(), password)
            if (auth.userInfo?.auth != 1 && auth.userInfo?.status?.equals("Active", true) != true) {
                error("Autenticação recusada pelo provedor (${auth.userInfo?.status ?: "credenciais inválidas"}).")
            }

            val safeLabel = sanitizeUrlLabel(normalizedBase)
            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = name.trim().ifBlank { "Provedor Xtream" },
                    sourceType = PlaylistSourceType.XTREAM_CODES,
                    encryptedSourceData = crypto.encrypt(normalizedBase),
                    encryptedUsername = crypto.encrypt(username.trim()),
                    encryptedPassword = crypto.encrypt(password),
                    sourceLabel = safeLabel,
                    epgUrl = "$normalizedBase/xmltv.php?username=${Uri.encode(username.trim())}&password=${Uri.encode(password)}",
                    status = PlaylistSyncStatus.SYNCING
                )
            )

            try {
                val count = syncXtreamContent(playlistId, normalizedBase, username.trim(), password)
                playlistDao.updateSyncResult(
                    id = playlistId,
                    status = PlaylistSyncStatus.CONNECTED,
                    message = "Conectado ao provedor",
                    count = count,
                    updatedAt = System.currentTimeMillis()
                )
                playlistDao.getById(playlistId)!!.toDomain()
            } catch (e: Exception) {
                playlistDao.deleteById(playlistId)
                throw IllegalStateException("Erro ao sincronizar provedor: ${e.message ?: "falha de conexão"}")
            }
        }
    }

    suspend fun refreshPlaylist(playlistId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val entity = playlistDao.getById(playlistId) ?: error("Lista não encontrada")
            if (!entity.isActive) return@runCatching
            playlistDao.updateSyncResult(entity.id, PlaylistSyncStatus.SYNCING, "Atualizando...", entity.itemCount, entity.lastUpdatedAt)
            try {
                val count = when (entity.sourceType) {
                    PlaylistSourceType.M3U_URL -> {
                        val url = crypto.decrypt(entity.encryptedSourceData)
                        mediaDao.deleteByPlaylist(entity.id)
                        val (parsedCount, detectedEpg) = downloadAndParseM3u(url, entity.id)
                        if (entity.epgUrl == null && detectedEpg != null) {
                            playlistDao.updateEpgUrl(entity.id, detectedEpg)
                        }
                        parsedCount
                    }
                    PlaylistSourceType.M3U_FILE -> {
                        val path = crypto.decrypt(entity.encryptedSourceData)
                        val file = File(path)
                        if (!file.exists()) error("Arquivo local não encontrado.")
                        mediaDao.deleteByPlaylist(entity.id)
                        var parsedCount = 0
                        file.inputStream().use { stream ->
                            m3uParser.parse(stream, entity.id) { batch ->
                                parsedCount += batch.size
                                kotlinx.coroutines.runBlocking { mediaDao.insertAll(batch) }
                            }
                        }
                        parsedCount
                    }
                    PlaylistSourceType.XTREAM_CODES -> {
                        val base = crypto.decrypt(entity.encryptedSourceData)
                        val user = crypto.decrypt(entity.encryptedUsername)
                        val pass = crypto.decrypt(entity.encryptedPassword)
                        val auth = xtreamApi.authenticate("$base/player_api.php", user, pass)
                        if (auth.userInfo?.auth != 1 && auth.userInfo?.status?.equals("Active", true) != true) {
                            playlistDao.updateSyncResult(
                                entity.id,
                                PlaylistSyncStatus.AUTH_ERROR,
                                "Erro de autenticação no provedor",
                                entity.itemCount,
                                entity.lastUpdatedAt
                            )
                            return@runCatching
                        }
                        mediaDao.deleteByPlaylist(entity.id)
                        syncXtreamContent(entity.id, base, user, pass)
                    }
                }
                playlistDao.updateSyncResult(
                    id = entity.id,
                    status = PlaylistSyncStatus.CONNECTED,
                    message = "Atualizado",
                    count = count,
                    updatedAt = System.currentTimeMillis()
                )
            } catch (e: Exception) {
                playlistDao.updateSyncResult(
                    id = entity.id,
                    status = PlaylistSyncStatus.NETWORK_ERROR,
                    message = e.message?.take(80) ?: "Erro de conexão",
                    count = entity.itemCount,
                    updatedAt = entity.lastUpdatedAt
                )
                throw e
            }
        }
    }

    suspend fun refreshAllActive(): Int = withContext(Dispatchers.IO) {
        val active = playlistDao.getActiveOnce()
        var synced = 0
        for (playlist in active) {
            if (refreshPlaylist(playlist.id).isSuccess) synced++
        }
        synced
    }

    suspend fun renamePlaylist(id: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) playlistDao.rename(id, clean)
    }

    suspend fun toggleActive(id: Long, active: Boolean) {
        val status = if (active) PlaylistSyncStatus.CONNECTED else PlaylistSyncStatus.DISABLED
        playlistDao.setActive(id, active, status)
    }

    suspend fun updateEpgUrl(id: Long, epgUrl: String?) {
        val clean = epgUrl?.trim()?.takeIf { m3uParser.isValidStreamUrl(it) }
        playlistDao.updateEpgUrl(id, clean)
        if (clean != null) settingsDataStore.setActiveEpgUrl(clean)
    }

    suspend fun deletePlaylist(id: Long) = withContext(Dispatchers.IO) {
        val entity = playlistDao.getById(id)
        if (entity?.sourceType == PlaylistSourceType.M3U_FILE) {
            val path = crypto.decrypt(entity.encryptedSourceData)
            if (path.isNotBlank()) runCatching { File(path).delete() }
        }
        playlistDao.deleteById(id)
    }

    private suspend fun checkLimit() {
        if (playlistDao.count() >= MAX_PLAYLISTS) {
            error("Limite máximo de $MAX_PLAYLISTS listas atingido.")
        }
    }

    private fun downloadAndParseM3u(url: String, playlistId: Long): Pair<Int, String?> {
        val request = Request.Builder().url(url).build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Servidor retornou HTTP ${response.code}")
            }
            val body = response.body ?: error("Resposta vazia da lista")
            var count = 0
            val result = body.byteStream().use { stream ->
                m3uParser.parse(stream, playlistId) { batch ->
                    count += batch.size
                    kotlinx.coroutines.runBlocking { mediaDao.insertAll(batch) }
                }
            }
            if (count == 0) error("Lista válida não encontrada ou sem itens reproduzíveis.")
            return count to result.detectedEpgUrl
        }
    }

    private suspend fun syncXtreamContent(
        playlistId: Long,
        base: String,
        user: String,
        pass: String
    ): Int {
        val endpoint = "$base/player_api.php"
        val liveCats = runCatching { xtreamApi.getCategories(endpoint, user, pass, "get_live_categories") }
            .getOrDefault(emptyList())
            .associate { (it.categoryId ?: "") to (it.categoryName ?: "Ao vivo") }

        val vodCats = runCatching { xtreamApi.getCategories(endpoint, user, pass, "get_vod_categories") }
            .getOrDefault(emptyList())
            .associate { (it.categoryId ?: "") to (it.categoryName ?: "Filmes") }

        val seriesCats = runCatching { xtreamApi.getCategories(endpoint, user, pass, "get_series_categories") }
            .getOrDefault(emptyList())
            .associate { (it.categoryId ?: "") to (it.categoryName ?: "Séries") }

        var total = 0

        val liveStreams = runCatching { xtreamApi.getLiveStreams(endpoint, user, pass) }.getOrDefault(emptyList())
        liveStreams.chunked(400).forEach { chunk ->
            val entities = chunk.mapNotNull { dto ->
                val sid = dto.streamId ?: return@mapNotNull null
                val catName = liveCats[dto.categoryId ?: ""] ?: "Ao vivo"
                val isRadio = dto.streamType?.contains("radio", true) == true ||
                    catName.contains("radio", true) || catName.contains("rádio", true)
                MediaItemEntity(
                    playlistId = playlistId,
                    externalId = "xt_live_$sid",
                    title = dto.name ?: "Canal $sid",
                    type = if (isRadio) MediaType.RADIO else MediaType.LIVE,
                    category = catName,
                    logoUrl = dto.streamIcon?.takeIf { m3uParser.isValidStreamUrl(it) },
                    streamUrl = if (isRadio) "$base/live/$user/$pass/$sid.mp3" else "$base/live/$user/$pass/$sid.m3u8",
                    channelNumber = dto.num,
                    tvgId = dto.epgChannelId
                )
            }
            if (entities.isNotEmpty()) {
                mediaDao.insertAll(entities)
                total += entities.size
            }
        }

        val vodStreams = runCatching { xtreamApi.getVodStreams(endpoint, user, pass) }.getOrDefault(emptyList())
        vodStreams.chunked(400).forEach { chunk ->
            val entities = chunk.mapNotNull { dto ->
                val sid = dto.streamId ?: return@mapNotNull null
                val ext = dto.containerExtension?.ifBlank { "mp4" } ?: "mp4"
                val catName = vodCats[dto.categoryId ?: ""] ?: "Filmes"
                MediaItemEntity(
                    playlistId = playlistId,
                    externalId = "xt_vod_$sid",
                    title = dto.name ?: "Filme $sid",
                    type = MediaType.MOVIE,
                    category = catName,
                    genre = catName,
                    logoUrl = dto.streamIcon?.takeIf { m3uParser.isValidStreamUrl(it) },
                    rating = dto.rating,
                    streamUrl = "$base/movie/$user/$pass/$sid.$ext",
                    allowOfflineDownload = false
                )
            }
            if (entities.isNotEmpty()) {
                mediaDao.insertAll(entities)
                total += entities.size
            }
        }

        val seriesList = runCatching { xtreamApi.getSeries(endpoint, user, pass) }.getOrDefault(emptyList())
        seriesList.take(80).forEach { seriesDto ->
            val seriesId = seriesDto.seriesId ?: return@forEach
            val catName = seriesCats[seriesDto.categoryId ?: ""] ?: "Séries"
            val info = runCatching {
                xtreamApi.getSeriesInfo(endpoint, user, pass, seriesId = seriesId)
            }.getOrNull()
            val episodesMap = info?.episodes.orEmpty()
            val entities = mutableListOf<MediaItemEntity>()
            episodesMap.forEach { (seasonKey, epList) ->
                val seasonNum = seasonKey.toIntOrNull() ?: 1
                epList.forEach { ep ->
                    val epId = ep.id ?: return@forEach
                    val ext = ep.containerExtension?.ifBlank { "mp4" } ?: "mp4"
                    entities.add(
                        MediaItemEntity(
                            playlistId = playlistId,
                            externalId = "xt_ep_$epId",
                            title = ep.title ?: "${seriesDto.name} T${seasonNum}E${ep.episodeNum ?: 1}",
                            type = MediaType.SERIES,
                            category = catName,
                            genre = seriesDto.genre ?: catName,
                            logoUrl = ep.info?.movieImage?.takeIf { m3uParser.isValidStreamUrl(it) }
                                ?: seriesDto.cover?.takeIf { m3uParser.isValidStreamUrl(it) },
                            backdropUrl = seriesDto.cover?.takeIf { m3uParser.isValidStreamUrl(it) },
                            description = ep.info?.plot ?: seriesDto.plot,
                            durationMinutes = ep.info?.durationSecs?.div(60),
                            year = seriesDto.releaseDate?.take(4)?.toIntOrNull(),
                            rating = seriesDto.rating,
                            seriesName = seriesDto.name ?: "Série $seriesId",
                            seasonNumber = seasonNum,
                            episodeNumber = ep.episodeNum ?: 1,
                            isAnime = catName.contains("anime", true),
                            streamUrl = "$base/series/$user/$pass/$epId.$ext"
                        )
                    )
                }
            }
            if (entities.isNotEmpty()) {
                mediaDao.insertAll(entities)
                total += entities.size
            }
        }

        return total
    }

    private fun normalizeServerBase(raw: String): String =
        raw.trim().trimEnd('/')

    private fun sanitizeUrlLabel(rawUrl: String): String =
        runCatching {
            val uri = URI(rawUrl)
            "${uri.scheme ?: "https"}://${uri.host ?: "servidor"}"
        }.getOrDefault("Lista privada")

    private fun PlaylistEntity.toDomain() = Playlist(
        id = id,
        name = name,
        sourceType = sourceType,
        sourceLabel = sourceLabel,
        epgUrl = epgUrl,
        isActive = isActive,
        status = status,
        statusMessage = statusMessage,
        itemCount = itemCount,
        lastUpdatedAt = lastUpdatedAt,
        createdAt = createdAt
    )
}
