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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.MediaItem
import com.example.domain.model.MediaType
import com.example.domain.model.SeriesSummary
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.ProfileAvatarBadge
import com.example.ui.components.SaimoBrandBadge
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.GraphiteOutline
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.HomeViewModel

@Composable
fun HomeScreen(
    onAddPlaylist: () -> Unit,
    onOpenLivePlayer: (Long) -> Unit,
    onOpenMovieDetail: (Long) -> Unit,
    onOpenSeriesDetail: (String) -> Unit,
    onOpenVideoPlayer: (Long) -> Unit,
    onOpenEpg: () -> Unit,
    onOpenRadios: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMultiScreen: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenLiveTab: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SaimoBrandBadge(modifier = Modifier.weight(1f))
                IconButton(onClick = onAddPlaylist) {
                    Icon(Icons.Filled.Add, contentDescription = "Adicionar lista")
                }
                ProfileAvatarBadge(
                    profile = state.activeProfile,
                    onClick = onOpenProfiles
                )
            }
        }

        if (state.playlists.isEmpty()) {
            item {
                EmptyCatalogState(
                    title = "Nenhuma lista importada",
                    description = "O SaimoPlay é um reprodutor privado. Importe sua lista M3U, arquivo local ou acesso Xtream Codes para começar.",
                    ctaLabel = stringResource(R.string.welcome_cta),
                    onCtaClick = onAddPlaylist
                )
            }
        } else {
            // Quick Feature Shortcuts Row (EPG, Multitela, Rádios, Downloads, Histórico)
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        QuickActionPill(Icons.Filled.GridView, "Multitela", ElectricBlue, onOpenMultiScreen)
                    }
                    item {
                        QuickActionPill(Icons.Filled.CalendarMonth, "Guia EPG", NeonViolet, onOpenEpg)
                    }
                    item {
                        QuickActionPill(Icons.Filled.Radio, "Rádios (${state.radioCount})", CyanAccent, onOpenRadios)
                    }
                    item {
                        QuickActionPill(Icons.Filled.Download, "Downloads", ElectricBlue, onOpenDownloads)
                    }
                    item {
                        QuickActionPill(Icons.Filled.History, "Histórico", NeonViolet, onOpenHistory)
                    }
                }
            }

            if (state.continueWatching.isNotEmpty()) {
                item {
                    SectionHeader(title = "Continuar assistindo")
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.continueWatching, key = { "cw_${it.media.id}" }) { item ->
                            val frac = if (item.durationMs > 0L) {
                                item.positionMs.toFloat() / item.durationMs.toFloat()
                            } else 0.1f
                            MediaPosterCard(
                                media = item.media,
                                progressFraction = frac,
                                onClick = { onOpenVideoPlayer(item.media.id) }
                            )
                        }
                    }
                }
            }

            if (state.recentChannels.isNotEmpty()) {
                item {
                    SectionHeader(title = "Últimos canais acessados", actionLabel = "Ver todos", onAction = onOpenLiveTab)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.recentChannels, key = { "ch_${it.media.id}" }) { entry ->
                            RecentChannelCard(
                                channel = entry.media,
                                onClick = { onOpenLivePlayer(entry.media.id) }
                            )
                        }
                    }
                }
            }

            if (state.recentMovies.isNotEmpty()) {
                item {
                    SectionHeader(title = "Filmes adicionados recentemente")
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.recentMovies, key = { "mov_${it.id}" }) { movie ->
                            MediaPosterCard(
                                media = movie,
                                onClick = { onOpenMovieDetail(movie.id) }
                            )
                        }
                    }
                }
            }

            if (state.seriesInProgress.isNotEmpty()) {
                item {
                    SectionHeader(title = "Séries em andamento")
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.seriesInProgress, key = { "ser_${it.seriesKey}" }) { series ->
                            SeriesSummaryCard(
                                series = series,
                                onClick = { onOpenSeriesDetail(series.title) }
                            )
                        }
                    }
                }
            }

            if (state.favorites.isNotEmpty()) {
                item {
                    SectionHeader(title = "Favoritos")
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.favorites, key = { "fav_${it.id}" }) { fav ->
                            MediaPosterCard(
                                media = fav,
                                isFavorite = true,
                                onClick = {
                                    when (fav.type) {
                                        MediaType.LIVE -> onOpenLivePlayer(fav.id)
                                        MediaType.MOVIE -> onOpenMovieDetail(fav.id)
                                        MediaType.SERIES -> onOpenSeriesDetail(fav.seriesName ?: fav.title)
                                        MediaType.RADIO -> onOpenRadios()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (state.categories.isNotEmpty()) {
                item {
                    SectionHeader(title = "Categorias disponíveis")
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.categories.take(24)) { category ->
                            AssistChip(
                                onClick = onOpenLiveTab,
                                label = { Text(category) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = GraphiteCard,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }

            if (state.history.isNotEmpty()) {
                item {
                    SectionHeader(title = "Histórico de reprodução", actionLabel = "Abrir", onAction = onOpenHistory)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.history.take(10), key = { "hist_${it.media.id}" }) { item ->
                            MediaPosterCard(
                                media = item.media,
                                onClick = {
                                    when (item.media.type) {
                                        MediaType.LIVE -> onOpenLivePlayer(item.media.id)
                                        MediaType.MOVIE -> onOpenMovieDetail(item.media.id)
                                        MediaType.SERIES -> onOpenVideoPlayer(item.media.id)
                                        MediaType.RADIO -> onOpenRadios()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = GraphiteCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun RecentChannelCard(channel: MediaItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteOutline)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(GraphiteElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!channel.logoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                } else {
                    Icon(Icons.Filled.LiveTv, contentDescription = null, tint = ElectricBlue)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(channel.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(channel.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SeriesSummaryCard(series: SeriesSummary, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteOutline)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(NeonViolet.copy(alpha = 0.25f), GraphiteElevated)
                        )
                    )
            ) {
                if (!series.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = series.posterUrl,
                        contentDescription = series.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(series.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${series.seasonCount} temp. • ${series.episodeCount} ep.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
