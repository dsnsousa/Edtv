package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.Playlist
import com.example.domain.model.PlaylistSyncStatus
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.SaimoTopBar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteOutline
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.ImportUiState
import com.example.ui.viewmodel.PlaylistsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AddListScreen(
    onBack: () -> Unit,
    onSelectM3u: () -> Unit,
    onSelectProvider: () -> Unit,
    onManageLists: () -> Unit
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            SaimoTopBar(
                title = "Adicionar Lista",
                subtitle = "Escolha como deseja importar seus conteúdos (máx. 10 listas)",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ImportMethodCard(
                icon = Icons.Filled.Link,
                accentColor = ElectricBlue,
                title = "Link M3U / M3U8",
                description = "Cole a URL da sua lista remota para baixar, categorizar e sincronizar automaticamente a cada 12 horas.",
                tag = "add_list_m3u_url_card",
                onClick = onSelectM3u
            )
            ImportMethodCard(
                icon = Icons.Filled.FolderOpen,
                accentColor = NeonViolet,
                title = "Arquivo M3U do Aparelho",
                description = "Selecione um arquivo .m3u ou .m3u8 salvo no armazenamento interno ou cartão SD sem permissões invasivas.",
                tag = "add_list_m3u_file_card",
                onClick = onSelectM3u
            )
            ImportMethodCard(
                icon = Icons.Filled.Dns,
                accentColor = LiveEmerald,
                title = "Acesso por Provedor (Xtream Codes)",
                description = "Conecte-se usando servidor, usuário e senha compatíveis com a API Xtream Codes para canais, filmes e séries.",
                tag = "add_list_xtream_card",
                onClick = onSelectProvider
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onManageLists,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Gerenciar listas existentes")
            }
        }
    }
}

@Composable
private fun ImportMethodCard(
    icon: ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    title: String,
    description: String,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteOutline)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(26.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ImportM3uScreen(
    onBack: () -> Unit,
    onImportedSuccess: () -> Unit,
    viewModel: PlaylistsViewModel = hiltViewModel()
) {
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    var useFileMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            if (name.isBlank()) name = "Lista Local"
        }
    }

    LaunchedEffect(importState) {
        if (importState is ImportUiState.Success) {
            viewModel.resetImportState()
            onImportedSuccess()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            SaimoTopBar(
                title = "Importar M3U",
                subtitle = "Link remoto ou arquivo .m3u / .m3u8",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = !useFileMode,
                    onClick = { useFileMode = false },
                    label = { Text("Link M3U") },
                    leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                FilterChip(
                    selected = useFileMode,
                    onClick = { useFileMode = true },
                    label = { Text("Arquivo Local") },
                    leadingIcon = { Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome da lista (ex: Minha Lista)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("m3u_name_input")
            )

            if (!useFileMode) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL da lista M3U / M3U8") },
                    placeholder = { Text("https://exemplo.com/lista.m3u8") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("m3u_url_input")
                )
            } else {
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("audio/x-mpegurl", "application/vnd.apple.mpegurl", "*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("m3u_pick_file_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedUri != null) "Arquivo selecionado" else "Selecionar arquivo .m3u / .m3u8"
                    )
                }
            }

            OutlinedTextField(
                value = epgUrl,
                onValueChange = { epgUrl = it },
                label = { Text("URL do Guia EPG XMLTV (opcional)") },
                placeholder = { Text("https://exemplo.com/epg.xml") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            when (val state = importState) {
                is ImportUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Text(state.message, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is ImportUiState.Error -> {
                    Text(state.message, color = LiveCrimson, style = MaterialTheme.typography.bodyMedium)
                }
                else -> {}
            }

            Button(
                onClick = {
                    if (!useFileMode) {
                        viewModel.importM3uUrl(name, url, epgUrl.ifBlank { null })
                    } else {
                        selectedUri?.let { uri ->
                            viewModel.importM3uFile(name, uri, epgUrl.ifBlank { null })
                        }
                    }
                },
                enabled = importState !is ImportUiState.Loading &&
                    ((!useFileMode && url.isNotBlank()) || (useFileMode && selectedUri != null)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("m3u_import_submit_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Icon(Icons.Filled.CloudDownload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("IMPORTAR LISTA", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ProviderLoginScreen(
    onBack: () -> Unit,
    onImportedSuccess: () -> Unit,
    viewModel: PlaylistsViewModel = hiltViewModel()
) {
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    LaunchedEffect(importState) {
        if (importState is ImportUiState.Success) {
            viewModel.resetImportState()
            onImportedSuccess()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            SaimoTopBar(
                title = "Login do Provedor",
                subtitle = "API compatível com Xtream Codes • Senha protegida no Keystore",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome de identificação") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("Endereço do servidor (URL)") },
                placeholder = { Text("http://servidor.exemplo:8080") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("xtream_server_input")
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Usuário") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("xtream_user_input")
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Senha") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Mostrar ou ocultar senha"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("xtream_password_input")
            )

            when (val state = importState) {
                is ImportUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Text(state.message, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is ImportUiState.Error -> {
                    Text(state.message, color = LiveCrimson, style = MaterialTheme.typography.bodyMedium)
                }
                else -> {}
            }

            Button(
                onClick = { viewModel.importXtreamProvider(name, serverUrl, username, password) },
                enabled = importState !is ImportUiState.Loading &&
                    serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("xtream_connect_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Text("CONECTAR E IMPORTAR", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ManageListsScreen(
    onBack: () -> Unit,
    onAddList: () -> Unit,
    viewModel: PlaylistsViewModel = hiltViewModel()
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val message by viewModel.actionMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message!!)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SaimoTopBar(
                title = "Gerenciar Listas",
                subtitle = "${playlists.size} de 10 listas cadastradas • Atualização a cada 12h",
                onBack = onBack,
                actions = {
                    if (playlists.isNotEmpty()) {
                        IconButton(onClick = { viewModel.refreshAll() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Atualizar todas as listas")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            if (playlists.isEmpty()) {
                EmptyCatalogState(
                    title = "Nenhuma lista cadastrada",
                    description = "Adicione uma lista M3U por URL, arquivo local ou provedor Xtream Codes.",
                    ctaLabel = "ADICIONAR MINHA LISTA",
                    onCtaClick = onAddList,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        PlaylistManageCard(
                            playlist = playlist,
                            onToggleActive = { viewModel.toggleActive(playlist.id, it) },
                            onRefresh = { viewModel.refreshPlaylist(playlist.id) },
                            onRename = { renameTarget = playlist },
                            onDelete = { viewModel.deletePlaylist(playlist.id) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        if (playlists.size < 10) {
                            Button(
                                onClick = onAddList,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Adicionar nova lista (${playlists.size}/10)")
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = GraphiteCard,
            title = { Text("Renomear lista") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nome da lista") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renamePlaylist(target.id, newName)
                    renameTarget = null
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PlaylistManageCard(
    playlist: Playlist,
    onToggleActive: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (playlist.status) {
        PlaylistSyncStatus.CONNECTED -> LiveEmerald
        PlaylistSyncStatus.SYNCING -> ElectricBlue
        PlaylistSyncStatus.AUTH_ERROR, PlaylistSyncStatus.NETWORK_ERROR -> LiveCrimson
        PlaylistSyncStatus.DISABLED -> AmberWarning
    }
    val statusLabel = when (playlist.status) {
        PlaylistSyncStatus.CONNECTED -> "Conectada"
        PlaylistSyncStatus.SYNCING -> "Sincronizando"
        PlaylistSyncStatus.AUTH_ERROR -> "Erro de autenticação"
        PlaylistSyncStatus.NETWORK_ERROR -> "Erro de conexão"
        PlaylistSyncStatus.DISABLED -> "Desativada"
    }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, GraphiteOutline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${playlist.sourceLabel} • ${playlist.itemCount} itens",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = playlist.isActive,
                    onCheckedChange = onToggleActive
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (playlist.lastUpdatedAt > 0L) {
                    Text(
                        text = "Atualizada em ${dateFormat.format(Date(playlist.lastUpdatedAt))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!playlist.statusMessage.isNullOrBlank()) {
                Text(
                    playlist.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Atualizar")
                }
                TextButton(onClick = onRename) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Renomear")
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Excluir lista", tint = LiveCrimson)
                }
            }
        }
    }
}
