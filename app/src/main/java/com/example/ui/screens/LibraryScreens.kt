package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.domain.model.MediaType
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.SaimoTopBar
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.GraphiteOutline
import com.example.ui.theme.LiveCrimson
import com.example.ui.viewmodel.CatalogViewModel
import com.example.ui.viewmodel.RadiosViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FavoritesScreen(
    onOpenLive: (Long) -> Unit,
    onOpenMovie: (Long) -> Unit,
    onOpenSeries: (String) -> Unit,
    onOpenRadios: () -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    var selectedType by remember { mutableStateOf<MediaType?>(null) }

    val filtered = remember(favorites, selectedType) {
        if (selectedType == null) favorites else favorites.filter { it.type == selectedType }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SaimoTopBar(
            title = "Favoritos",
            subtitle = "${filtered.size} item(ns) salvos neste perfil"
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("Todos") }
                )
            }
            item {
                FilterChip(
                    selected = selectedType == MediaType.LIVE,
                    onClick = { selectedType = MediaType.LIVE },
                    label = { Text("Ao vivo") }
                )
            }
            item {
                FilterChip(
                    selected = selectedType == MediaType.MOVIE,
                    onClick = { selectedType = MediaType.MOVIE },
                    label = { Text("Filmes") }
                )
            }
            item {
                FilterChip(
                    selected = selectedType == MediaType.SERIES,
                    onClick = { selectedType = MediaType.SERIES },
                    label = { Text("Séries") }
                )
            }
            item {
                FilterChip(
                    selected = selectedType == MediaType.RADIO,
                    onClick = { selectedType = MediaType.RADIO },
                    label = { Text("Rádios") }
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyCatalogState(
                title = "Nenhum favorito ainda",
                description = "Toque no ícone de marcador em canais, filmes, séries ou rádios para salvá-los neste perfil.",
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (item.type) {
                                    MediaType.LIVE -> onOpenLive(item.id)
                                    MediaType.MOVIE -> onOpenMovie(item.id)
                                    MediaType.SERIES -> onOpenSeries(item.seriesName ?: item.title)
                                    MediaType.RADIO -> onOpenRadios()
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                        border = BorderStroke(1.dp, GraphiteOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GraphiteElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!item.logoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.logoUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text("${item.type.name} • ${item.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.toggleFavorite(item.id) }) {
                                Icon(Icons.Filled.Bookmark, contentDescription = "Remover favorito", tint = ElectricBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenLive: (Long) -> Unit,
    onOpenVideo: (Long) -> Unit,
    onOpenRadios: () -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val dateFormat = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            SaimoTopBar(
                title = "Histórico de Reprodução",
                subtitle = "${history.size} registro(s)",
                onBack = onBack,
                actions = {
                    if (history.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearHistory() }) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = LiveCrimson)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Limpar", color = LiveCrimson)
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (history.isEmpty()) {
            EmptyCatalogState(
                title = "Histórico vazio",
                description = "Os canais, filmes e episódios assistidos neste perfil aparecerão aqui.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(history, key = { it.media.id }) { entry ->
                    val frac = if (entry.durationMs > 0L) {
                        (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (entry.media.type) {
                                    MediaType.LIVE -> onOpenLive(entry.media.id)
                                    MediaType.MOVIE, MediaType.SERIES -> onOpenVideo(entry.media.id)
                                    MediaType.RADIO -> onOpenRadios()
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                        border = BorderStroke(1.dp, GraphiteOutline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.media.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    Text(
                                        "${entry.media.category} • ${dateFormat.format(Date(entry.watchedAt))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Retomar", tint = ElectricBlue)
                            }
                            if (frac > 0f && entry.media.type != MediaType.LIVE) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier.fillMaxWidth().height(3.dp),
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

@Composable
fun RadiosScreen(
    onBack: () -> Unit,
    onAddPlaylist: () -> Unit,
    viewModel: RadiosViewModel = hiltViewModel()
) {
    val radios by viewModel.radios.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentRadio by viewModel.currentRadio.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val volume by viewModel.volume.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("Todas") }
    val categories = remember(radios) {
        listOf("Todas") + radios.map { it.category }.distinct().sorted()
    }
    val filtered = remember(radios, selectedCategory) {
        if (selectedCategory == "Todas") radios else radios.filter { it.category == selectedCategory }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            SaimoTopBar(
                title = "Rádios",
                subtitle = "Reprodução em segundo plano e controles na tela de bloqueio",
                onBack = onBack
            )
        },
        bottomBar = {
            currentRadio?.let { radio ->
                Surface(
                    color = GraphiteElevated,
                    border = BorderStroke(1.dp, GraphiteOutline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Radio, contentDescription = null, tint = CyanAccent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(radio.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text(
                                    if (isPlaying) "Tocando em segundo plano" else "Pausado",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyanAccent
                                )
                            }
                            IconButton(
                                onClick = { viewModel.togglePlayPause() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(ElectricBlue)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                                    tint = Color.White
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = "Volume", modifier = Modifier.size(18.dp))
                            Slider(
                                value = volume,
                                onValueChange = { viewModel.setVolume(it) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (radios.isEmpty()) {
                EmptyCatalogState(
                    title = "Nenhuma rádio na lista",
                    description = "Importe uma lista M3U com estações de rádio (radio=\"true\" ou categoria Rádio).",
                    ctaLabel = "ADICIONAR MINHA LISTA",
                    onCtaClick = onAddPlaylist,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { radio ->
                        val isFav = radio.id in favoriteIds
                        val isCurrent = currentRadio?.id == radio.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.playRadio(radio) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) ElectricBlue.copy(alpha = 0.16f) else GraphiteCard
                            ),
                            border = BorderStroke(1.dp, if (isCurrent) ElectricBlue else GraphiteOutline)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GraphiteElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!radio.logoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = radio.logoUrl,
                                            contentDescription = radio.title,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(4.dp)
                                        )
                                    } else {
                                        Icon(Icons.Filled.Radio, contentDescription = null, tint = CyanAccent)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(radio.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    Text(radio.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.toggleFavorite(radio.id) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = "Favoritar rádio",
                                        tint = if (isFav) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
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
