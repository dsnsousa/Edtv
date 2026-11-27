package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.DownloadStatus
import com.example.domain.model.SortOption
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SaimoTopBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.ObsidianBlack
import com.example.ui.viewmodel.CatalogViewModel

@Composable
fun MoviesScreen(
    onOpenMovieDetail: (Long) -> Unit,
    onAddPlaylist: () -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val movies by viewModel.movies.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val sortOption by viewModel.movieSort.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("Todos") }
    var selectedYear by remember { mutableStateOf("Todos") }
    var selectedRating by remember { mutableStateOf("Todas") }

    val genres = remember(movies) {
        listOf("Todos") + movies.mapNotNull { it.genre ?: it.category }.distinct().sorted()
    }
    val years = remember(movies) {
        listOf("Todos") + movies.mapNotNull { it.year?.toString() }.distinct().sortedDescending()
    }
    val ratings = remember(movies) {
        listOf("Todas") + movies.mapNotNull { it.rating?.takeIf { r -> r.isNotBlank() } }.distinct().sorted()
    }

    val filtered = remember(movies, searchQuery, selectedGenre, selectedYear, selectedRating, sortOption) {
        val base = movies.filter { m ->
            val matchName = searchQuery.isBlank() || m.title.contains(searchQuery, ignoreCase = true)
            val matchGenre = selectedGenre == "Todos" || (m.genre ?: m.category) == selectedGenre
            val matchYear = selectedYear == "Todos" || m.year?.toString() == selectedYear
            val matchRating = selectedRating == "Todas" || m.rating == selectedRating
            matchName && matchGenre && matchYear && matchRating
        }
        when (sortOption) {
            SortOption.RECENT -> base.sortedByDescending { it.addedAt }
            SortOption.ALPHABETICAL -> base.sortedBy { it.title }
            SortOption.YEAR_DESC -> base.sortedByDescending { it.year ?: 0 }
            SortOption.RATING_DESC -> base.sortedByDescending { it.ageRatingNumeric ?: 0 }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SaimoTopBar(
            title = "Filmes",
            subtitle = "${filtered.size} título(s) da sua lista"
        )

        if (movies.isEmpty()) {
            EmptyCatalogState(
                title = "Nenhum filme na sua lista",
                description = "Adicione uma lista M3U ou provedor com filmes VOD para explorar seu catálogo.",
                ctaLabel = stringResource(R.string.welcome_cta),
                onCtaClick = onAddPlaylist,
                modifier = Modifier.weight(1f)
            )
        } else {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar filme por nome...") },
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
                    .testTag("movies_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Sort & Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SortOption.entries) { opt ->
                    FilterChip(
                        selected = sortOption == opt,
                        onClick = { viewModel.setMovieSort(opt) },
                        label = { Text(opt.label) }
                    )
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(genres) { genre ->
                    FilterChip(
                        selected = selectedGenre == genre,
                        onClick = { selectedGenre = genre },
                        label = { Text(genre) }
                    )
                }
                if (years.size > 1) {
                    items(years.drop(1)) { yr ->
                        FilterChip(
                            selected = selectedYear == yr,
                            onClick = { selectedYear = if (selectedYear == yr) "Todos" else yr },
                            label = { Text(yr) }
                        )
                    }
                }
                if (ratings.size > 1) {
                    items(ratings.drop(1)) { rt ->
                        FilterChip(
                            selected = selectedRating == rt,
                            onClick = { selectedRating = if (selectedRating == rt) "Todas" else rt },
                            label = { Text("Classif. $rt") }
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 132.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(filtered, key = { it.id }) { movie ->
                    MediaPosterCard(
                        media = movie,
                        isFavorite = movie.id in favoriteIds,
                        onClick = { onOpenMovieDetail(movie.id) },
                        onToggleFavorite = { viewModel.toggleFavorite(movie.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun MovieDetailScreen(
    movieId: Long,
    onBack: () -> Unit,
    onWatch: (Long) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val movie by viewModel.observeMedia(movieId).collectAsStateWithLifecycle(initialValue = null)
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val downloadItem by viewModel.observeDownloadForMedia(movieId).collectAsStateWithLifecycle(initialValue = null)
    val feedback by viewModel.downloadFeedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback!!)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SaimoTopBar(title = movie?.title ?: "Detalhes do Filme", onBack = onBack)
        }
    ) { padding ->
        val item = movie
        if (item == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Carregando detalhes...")
            }
        } else {
            val isFav = item.id in favoriteIds
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .background(GraphiteElevated)
                ) {
                    val artwork = item.backdropUrl ?: item.logoUrl
                    if (!artwork.isNullOrBlank()) {
                        AsyncImage(
                            model = artwork,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, ObsidianBlack)
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(item.title, style = MaterialTheme.typography.headlineLarge)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item.year?.let { MetaBadge("$it") }
                        item.durationMinutes?.let { MetaBadge("$it min") }
                        item.rating?.let { MetaBadge(it) }
                        MetaBadge(item.genre ?: item.category)
                    }

                    Text(
                        text = item.description?.takeIf { it.isNotBlank() }
                            ?: "Sem sinopse fornecida pela lista importada.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { onWatch(item.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("movie_watch_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_watch), style = MaterialTheme.typography.labelLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.toggleFavorite(item.id) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isFav) "Favoritado" else "Favoritar")
                        }
                        if (item.allowOfflineDownload) {
                            OutlinedButton(
                                onClick = { viewModel.requestDownload(item) },
                                enabled = downloadItem?.status != DownloadStatus.DOWNLOADING &&
                                    downloadItem?.status != DownloadStatus.COMPLETED,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    when (downloadItem?.status) {
                                        DownloadStatus.COMPLETED -> "Baixado"
                                        DownloadStatus.DOWNLOADING -> "Baixando..."
                                        else -> "Baixar"
                                    }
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
private fun MetaBadge(text: String) {
    Surface(
        color = GraphiteElevated,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
