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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.SaimoTopBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.GraphiteOutline
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.viewmodel.CatalogViewModel

@Composable
fun SeriesScreen(
    onOpenSeriesDetail: (String) -> Unit,
    onAddPlaylist: () -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val allSeries by viewModel.seriesList.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("Todos") } // Todos, Séries, Animes

    val filtered = remember(allSeries, searchQuery, filterTab) {
        allSeries.filter { s ->
            val matchType = when (filterTab) {
                "Animes" -> s.isAnime
                "Séries" -> !s.isAnime
                else -> true
            }
            val matchQuery = searchQuery.isBlank() || s.title.contains(searchQuery, ignoreCase = true)
            matchType && matchQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SaimoTopBar(
            title = "Séries e Animes",
            subtitle = "${filtered.size} título(s)"
        )

        if (allSeries.isEmpty()) {
            EmptyCatalogState(
                title = "Nenhuma série ou anime",
                description = "Importe uma lista com séries ou conecte seu provedor Xtream Codes.",
                ctaLabel = stringResource(R.string.welcome_cta),
                onCtaClick = onAddPlaylist,
                modifier = Modifier.weight(1f)
            )
        } else {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar série ou anime...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Limpar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("series_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("Todos", "Séries", "Animes")) { tab ->
                    FilterChip(
                        selected = filterTab == tab,
                        onClick = { filterTab = tab },
                        label = { Text(tab) }
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 136.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(filtered, key = { it.seriesKey }) { series ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSeriesDetail(series.title) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                        border = BorderStroke(1.dp, GraphiteOutline)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(NeonViolet.copy(alpha = 0.25f), GraphiteElevated)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!series.posterUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = series.posterUrl,
                                        contentDescription = series.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Filled.Tv, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(36.dp))
                                }
                            }
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(series.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${series.seasonCount} temp. • ${series.episodeCount} ep.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
fun SeriesDetailScreen(
    seriesName: String,
    onBack: () -> Unit,
    onPlayEpisode: (Long) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val episodes by viewModel.observeSeriesEpisodes(seriesName).collectAsStateWithLifecycle(initialValue = emptyList())
    val completedIds by viewModel.completedIds.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    val seasons = remember(episodes) {
        episodes.map { it.seasonNumber ?: 1 }.distinct().sorted()
    }
    var selectedSeason by remember(seasons) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }

    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes.filter { (it.seasonNumber ?: 1) == selectedSeason }
    }
    val nextEpisode = remember(episodes, completedIds) {
        episodes.firstOrNull { it.id !in completedIds } ?: episodes.firstOrNull()
    }
    val historyByMedia = remember(history) { history.associateBy { it.media.id } }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            SaimoTopBar(title = seriesName, onBack = onBack)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val first = episodes.firstOrNull()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(GraphiteElevated)
                ) {
                    val cover = first?.backdropUrl ?: first?.logoUrl
                    if (!cover.isNullOrBlank()) {
                        AsyncImage(
                            model = cover,
                            contentDescription = seriesName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianBlack)))
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(seriesName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            first?.description?.takeIf { it.isNotBlank() } ?: "${episodes.size} episódio(s) disponíveis",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }

            if (nextEpisode != null) {
                item {
                    Button(
                        onClick = { onPlayEpisode(nextEpisode.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PRÓXIMO EPISÓDIO • T${nextEpisode.seasonNumber ?: 1}E${nextEpisode.episodeNumber ?: 1}")
                    }
                }
            }

            if (seasons.size > 1) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(seasons) { s ->
                            FilterChip(
                                selected = selectedSeason == s,
                                onClick = { selectedSeason = s },
                                label = { Text("Temporada $s") }
                            )
                        }
                    }
                }
            }

            items(seasonEpisodes, key = { it.id }) { ep ->
                val isWatched = ep.id in completedIds
                val hist = historyByMedia[ep.id]
                val progress = if (hist != null && hist.durationMs > 0L) {
                    (hist.positionMs.toFloat() / hist.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onPlayEpisode(ep.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                    border = BorderStroke(1.dp, GraphiteOutline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 86.dp, height = 54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GraphiteElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!ep.logoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ep.logoUrl,
                                        contentDescription = ep.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "E${ep.episodeNumber ?: 1} • ${ep.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!ep.description.isNullOrBlank()) {
                                    Text(
                                        text = ep.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.toggleEpisodeWatched(ep, isWatched) }) {
                                Icon(
                                    imageVector = if (isWatched) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (isWatched) "Marcado como assistido" else "Marcar como assistido",
                                    tint = if (isWatched) LiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (progress > 0f && !isWatched) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { progress },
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
