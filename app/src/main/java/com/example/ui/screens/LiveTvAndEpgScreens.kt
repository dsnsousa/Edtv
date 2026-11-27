package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ChannelListTile
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.SaimoTopBar
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteOutline
import com.example.ui.viewmodel.CatalogViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiveTvScreen(
    onOpenChannel: (Long) -> Unit,
    onOpenEpg: () -> Unit,
    onOpenMultiScreen: () -> Unit,
    onAddPlaylist: () -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val channels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val epgWindow by viewModel.epgWindow.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var onlyFavorites by remember { mutableStateOf(false) }

    val categories = remember(channels) {
        listOf("Todos") + channels.map { it.category }.distinct().sorted()
    }
    val filtered = remember(channels, searchQuery, selectedCategory, onlyFavorites, favoriteIds) {
        channels.filter { ch ->
            val matchesCat = selectedCategory == "Todos" || ch.category == selectedCategory
            val matchesFav = !onlyFavorites || ch.id in favoriteIds
            val matchesQuery = searchQuery.isBlank() ||
                ch.title.contains(searchQuery, ignoreCase = true) ||
                ch.channelNumber?.toString()?.contains(searchQuery) == true
            matchesCat && matchesFav && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SaimoTopBar(
            title = "TV ao Vivo",
            subtitle = "${filtered.size} canal(is) disponíveis",
            actions = {
                IconButton(onClick = onOpenMultiScreen) {
                    Icon(Icons.Filled.GridView, contentDescription = "Modo Multitela")
                }
                IconButton(onClick = onOpenEpg) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = "Guia EPG")
                }
            }
        )

        if (channels.isEmpty()) {
            EmptyCatalogState(
                title = "Nenhum canal ao vivo",
                description = "Importe uma lista M3U ou conecte seu provedor para assistir aos seus canais ao vivo.",
                ctaLabel = "ADICIONAR MINHA LISTA",
                onCtaClick = onAddPlaylist,
                modifier = Modifier.weight(1f)
            )
        } else {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar canal ou número...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Limpar busca")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("live_tv_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = onlyFavorites,
                        onClick = { onlyFavorites = !onlyFavorites },
                        label = { Text("Favoritos") }
                    )
                }
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val nowMs = System.currentTimeMillis()
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { channel ->
                    val currentProg = channel.tvgId?.let { tvgId ->
                        epgWindow[tvgId]?.firstOrNull { it.isCurrent(nowMs) }?.title
                    }
                    ChannelListTile(
                        channel = channel,
                        currentProgramTitle = currentProg,
                        isFavorite = channel.id in favoriteIds,
                        onClick = { onOpenChannel(channel.id) },
                        onToggleFavorite = { viewModel.toggleFavorite(channel.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun EpgGuideScreen(
    onBack: () -> Unit,
    onOpenChannel: (Long) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val channels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val epgWindow by viewModel.epgWindow.collectAsStateWithLifecycle()
    val reminders by viewModel.epgReminders.collectAsStateWithLifecycle()
    val savedEpgUrl by viewModel.activeEpgUrl.collectAsStateWithLifecycle()
    val statusMsg by viewModel.epgStatusMessage.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncingEpg.collectAsStateWithLifecycle()

    var urlInput by remember(savedEpgUrl) { mutableStateOf(savedEpgUrl.orEmpty()) }
    val snackbarHostState = remember { SnackbarHostState() }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(statusMsg) {
        if (statusMsg != null) {
            snackbarHostState.showSnackbar(statusMsg!!)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SaimoTopBar(
                title = "Guia de Programação (EPG)",
                subtitle = "XMLTV em tempo real e lembretes",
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("URL XMLTV do guia EPG") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { viewModel.importEpg(urlInput) },
                    enabled = !isSyncing && urlInput.isNotBlank(),
                    modifier = Modifier.height(54.dp)
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                    } else {
                        Text("Importar")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (channels.isEmpty()) {
                EmptyCatalogState(
                    title = "Nenhum canal na lista",
                    description = "Adicione uma lista de canais para associar os programas do guia XMLTV."
                )
            } else {
                val nowMs = System.currentTimeMillis()
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(channels, key = { it.id }) { channel ->
                        val progs = channel.tvgId?.let { epgWindow[it] }.orEmpty()
                        val current = progs.firstOrNull { it.isCurrent(nowMs) }
                        val next = progs.firstOrNull { it.startTimeMs > nowMs }
                        val nextHasReminder = next != null && reminders.any { it.programId == next.id }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                            border = BorderStroke(1.dp, GraphiteOutline)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = channel.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = { onOpenChannel(channel.id) }) {
                                        Text("Assistir")
                                    }
                                }
                                if (current == null && next == null) {
                                    Text(
                                        text = "Sem guia EPG para este canal • Categoria: ${channel.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    current?.let { prog ->
                                        Text(
                                            text = "Agora (${timeFormat.format(Date(prog.startTimeMs))} - ${timeFormat.format(Date(prog.endTimeMs))}): ${prog.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CyanAccent
                                        )
                                        LinearProgressIndicator(
                                            progress = { prog.progressAt(nowMs) },
                                            modifier = Modifier.fillMaxWidth().height(4.dp),
                                            color = ElectricBlue,
                                            trackColor = GraphiteOutline
                                        )
                                        if (!prog.description.isNullOrBlank()) {
                                            Text(
                                                text = prog.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                    next?.let { prog ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "A seguir (${timeFormat.format(Date(prog.startTimeMs))}): ${prog.title}",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                    viewModel.toggleEpgReminder(prog, channel.title)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (nextHasReminder) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                                                    contentDescription = "Lembrete de programação",
                                                    tint = if (nextHasReminder) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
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
        }
    }
}
