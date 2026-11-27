package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.DownloadStatus
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.SaimoTopBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteOutline
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LiveEmerald
import com.example.ui.viewmodel.DownloadsViewModel

@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    onPlayOffline: (Long) -> Unit,
    viewModel: DownloadsViewModel = hiltViewModel()
) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val usedBytes by viewModel.usedBytes.collectAsStateWithLifecycle()
    val usedMb = usedBytes / (1024f * 1024f)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            SaimoTopBar(
                title = "Downloads Offline",
                subtitle = "Espaço ocupado: ${String.format("%.1f", usedMb)} MB",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Surface(
                color = GraphiteCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GraphiteOutline)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = ElectricBlue)
                    Text(
                        text = stringResource(R.string.downloads_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (downloads.isEmpty()) {
                EmptyCatalogState(
                    title = "Nenhum download salvo",
                    description = "Quando um filme ou episódio da sua lista permitir expressamente o armazenamento offline, o botão Baixar ficará disponível nos detalhes.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(downloads, key = { it.id }) { item ->
                        val progress = if (item.totalBytes > 0L) {
                            (item.bytesDownloaded.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else 0f

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                            border = BorderStroke(1.dp, GraphiteOutline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                                        val statusText = when (item.status) {
                                            DownloadStatus.QUEUED -> "Na fila"
                                            DownloadStatus.DOWNLOADING -> "Baixando (${(progress * 100).toInt()}%)"
                                            DownloadStatus.PAUSED -> "Pausado"
                                            DownloadStatus.COMPLETED -> "Pronto para assistir offline"
                                            DownloadStatus.FAILED -> item.errorMessage ?: "Falha no download"
                                            DownloadStatus.NOT_ALLOWED -> "Não autorizado pela origem"
                                        }
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (item.status == DownloadStatus.COMPLETED) LiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    when (item.status) {
                                        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                            IconButton(onClick = { viewModel.pause(item.id) }) {
                                                Icon(Icons.Filled.Pause, contentDescription = "Pausar")
                                            }
                                        }
                                        DownloadStatus.PAUSED, DownloadStatus.FAILED -> {
                                            IconButton(onClick = { viewModel.resume(item.id) }) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = "Retomar")
                                            }
                                        }
                                        DownloadStatus.COMPLETED -> {
                                            IconButton(onClick = { onPlayOffline(item.mediaId) }) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = "Reproduzir offline", tint = ElectricBlue)
                                            }
                                        }
                                        else -> {}
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(onClick = { viewModel.delete(item.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Excluir download", tint = LiveCrimson)
                                    }
                                }
                                if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.PAUSED) {
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth().height(4.dp),
                                        color = ElectricBlue,
                                        trackColor = GraphiteOutline
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
