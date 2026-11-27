package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.MediaType
import com.example.domain.model.UserProfile
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.PinEntryDialog
import com.example.ui.components.ProfileAvatarBadge
import com.example.ui.components.SaimoTopBar
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteOutline
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBlack
import com.example.ui.viewmodel.CatalogViewModel
import com.example.ui.viewmodel.ProfilesViewModel

@Composable
fun ProfilesScreen(
    onBack: () -> Unit,
    onEnterKidsMode: () -> Unit,
    viewModel: ProfilesViewModel = hiltViewModel()
) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingExitTarget by remember { mutableStateOf<UserProfile?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message!!)
            if (message == "PIN incorreto.") pinError = message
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
                title = "Perfis de Usuário",
                subtitle = "${profiles.size} de 10 perfis locais",
                onBack = onBack,
                actions = {
                    if (profiles.size < 10 && activeProfile?.isKids != true) {
                        IconButton(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = "Novo perfil")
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
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(profiles, key = { it.id }) { profile ->
                    val isSelected = profile.id == activeProfile?.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val current = activeProfile
                                if (current?.isKids == true && !profile.isKids) {
                                    pinError = null
                                    pendingExitTarget = profile
                                } else {
                                    viewModel.switchProfile(profile.id)
                                    if (profile.isKids) onEnterKidsMode()
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) ElectricBlue.copy(alpha = 0.16f) else GraphiteCard
                        ),
                        border = BorderStroke(1.dp, if (isSelected) ElectricBlue else GraphiteOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProfileAvatarBadge(profile = profile, size = 48.dp, onClick = {})
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(profile.name, style = MaterialTheme.typography.titleMedium)
                                    if (profile.isKids) {
                                        Surface(color = LiveEmerald.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                "Infantil ≤12",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LiveEmerald,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (isSelected) "Perfil ativo" else "Toque para alternar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Filled.Check, contentDescription = "Ativo", tint = ElectricBlue)
                            }
                            if (profiles.size > 1 && activeProfile?.isKids != true && !isSelected) {
                                IconButton(onClick = { viewModel.deleteProfile(profile.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Excluir perfil", tint = LiveCrimson)
                                }
                            }
                        }
                    }
                }
            }

            if (activeProfile?.isKids != true && profiles.size < 10) {
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .height(52.dp)
                        .testTag("create_profile_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Criar novo perfil")
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var isKids by remember { mutableStateOf(false) }
        var pin by remember { mutableStateOf("") }
        var avatarKey by remember { mutableStateOf("avatar_blue") }
        val avatars = listOf("avatar_blue", "avatar_violet", "avatar_cyan", "avatar_kids", "avatar_crimson")

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = GraphiteCard,
            title = { Text("Novo Perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nome do perfil") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Escolha um avatar", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        avatars.forEach { key ->
                            val col = when (key) {
                                "avatar_violet" -> NeonViolet
                                "avatar_cyan" -> CyanAccent
                                "avatar_kids" -> LiveEmerald
                                "avatar_crimson" -> LiveCrimson
                                else -> ElectricBlue
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(col.copy(alpha = 0.25f))
                                    .border(if (avatarKey == key) 2.dp else 1.dp, col, CircleShape)
                                    .clickable { avatarKey = key },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (key == "avatar_kids") Icons.Filled.ChildCare else Icons.Filled.Person,
                                    contentDescription = key,
                                    tint = col,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Perfil Infantil (≤ 12 anos)", style = MaterialTheme.typography.titleSmall)
                            Text("Bloqueia ajustes e exige PIN para sair", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isKids,
                            onCheckedChange = {
                                isKids = it
                                if (it) avatarKey = "avatar_kids"
                            }
                        )
                    }
                    if (isKids) {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                            label = { Text("PIN de 4 dígitos para sair") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createProfile(name, avatarKey, isKids, pin.takeIf { isKids })
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank() && (!isKids || pin.length == 4)
                ) { Text("Criar") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar") }
            }
        )
    }

    pendingExitTarget?.let { target ->
        val currentKidsId = activeProfile?.id ?: return@let
        PinEntryDialog(
            title = "Sair do Perfil Infantil",
            subtitle = "Digite o PIN de 4 dígitos para trocar para o perfil ${target.name}.",
            errorText = pinError,
            onDismiss = { pendingExitTarget = null },
            onConfirm = { entered ->
                viewModel.verifyAndExitKidsMode(currentKidsId, entered, target.id) {
                    pendingExitTarget = null
                    onBack()
                }
            }
        )
    }
}

@Composable
fun KidsProfileScreen(
    onOpenMovie: (Long) -> Unit,
    onOpenSeries: (String) -> Unit,
    onOpenLive: (Long) -> Unit,
    onExitedKidsMode: () -> Unit,
    profilesViewModel: ProfilesViewModel = hiltViewModel(),
    catalogViewModel: CatalogViewModel = hiltViewModel()
) {
    val activeProfile by profilesViewModel.activeProfile.collectAsStateWithLifecycle()
    val profiles by profilesViewModel.profiles.collectAsStateWithLifecycle()
    val movies by catalogViewModel.movies.collectAsStateWithLifecycle()
    val channels by catalogViewModel.liveChannels.collectAsStateWithLifecycle()
    val series by catalogViewModel.seriesList.collectAsStateWithLifecycle()
    val message by profilesViewModel.message.collectAsStateWithLifecycle()

    var showExitPin by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(message) {
        if (message == "PIN incorreto.") {
            pinError = message
            profilesViewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            SaimoTopBar(
                title = "Perfil Infantil",
                subtitle = activeProfile?.name ?: "Modo Kids",
                actions = {
                    OutlinedButton(
                        onClick = {
                            pinError = null
                            showExitPin = true
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sair")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kids_banner),
                        contentDescription = "Banner Perfil Infantil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.8f))))
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(16.dp))
                            Text("Filtro até 12 anos • Ajustes bloqueados", style = MaterialTheme.typography.labelMedium, color = LiveEmerald)
                        }
                        Text(
                            "O filtro infantil utiliza as classificações e categorias informadas pela sua lista. Listas sem metadados podem conter títulos sem classificação.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            if (movies.isEmpty() && channels.isEmpty() && series.isEmpty()) {
                item {
                    EmptyCatalogState(
                        title = "Nenhum conteúdo infantil disponível",
                        description = "Adicione uma lista com conteúdos infantis ou classificação até 12 anos."
                    )
                }
            } else {
                if (channels.isNotEmpty()) {
                    item {
                        Text("Canais seguros", style = MaterialTheme.typography.titleLarge)
                    }
                    items(channels.take(10), key = { "kc_${it.id}" }) { ch ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenLive(ch.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = GraphiteCard)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(ch.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text(ch.category, style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                            }
                        }
                    }
                }

                if (movies.isNotEmpty()) {
                    item {
                        Text("Filmes para crianças", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(movies, key = { "km_${it.id}" }) { movie ->
                                MediaPosterCard(
                                    media = movie,
                                    onClick = { onOpenMovie(movie.id) }
                                )
                            }
                        }
                    }
                }

                if (series.isNotEmpty()) {
                    item {
                        Text("Séries e Desenhos", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(series, key = { "ks_${it.seriesKey}" }) { s ->
                                Button(
                                    onClick = { onOpenSeries(s.title) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GraphiteCard)
                                ) {
                                    Text(s.title)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExitPin) {
        val current = activeProfile
        val adultTarget = profiles.firstOrNull { !it.isKids } ?: profiles.firstOrNull()
        if (current != null && adultTarget != null) {
            PinEntryDialog(
                title = "Sair do Modo Infantil",
                subtitle = "Informe o PIN de 4 dígitos para retornar aos perfis normais.",
                errorText = pinError,
                onDismiss = { showExitPin = false },
                onConfirm = { entered ->
                    profilesViewModel.verifyAndExitKidsMode(current.id, entered, adultTarget.id) {
                        showExitPin = false
                        onExitedKidsMode()
                    }
                }
            )
        }
    }
}
