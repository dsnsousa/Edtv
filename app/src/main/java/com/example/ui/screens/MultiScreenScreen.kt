package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.ExoPlayer
import com.example.domain.model.AspectRatioMode
import com.example.domain.model.MediaItem
import com.example.domain.model.PlaybackQualityPref
import com.example.player.SaimoPlayerManager
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.SaimoTopBar
import com.example.ui.components.SaimoVideoSurface
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteOutline
import com.example.ui.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiScreenScreen(
    initialPrimaryId: Long,
    initialSecondaryId: Long,
    onBack: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val channels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val capability = viewModel.dualDecoderCapability
    val context = LocalContext.current
    val playerManager = remember { SaimoPlayerManager(context.applicationContext) }

    var primaryChannel by remember { mutableStateOf<MediaItem?>(null) }
    var secondaryChannel by remember { mutableStateOf<MediaItem?>(null) }
    var audioPane by remember { mutableIntStateOf(0) } // 0 = top/left, 1 = bottom/right
    var splitWeight by remember { mutableFloatStateOf(0.5f) }
    var pickingForPane by remember { mutableStateOf<Int?>(null) }

    val playerA: ExoPlayer? = remember(capability.supported) {
        if (capability.supported) {
            playerManager.createPlayer(qualityPref = PlaybackQualityPref.MEDIUM, lowMemoryMode = true)
        } else null
    }
    val playerB: ExoPlayer? = remember(capability.supported) {
        if (capability.supported) {
            playerManager.createPlayer(qualityPref = PlaybackQualityPref.MEDIUM, lowMemoryMode = true)
        } else null
    }

    LaunchedEffect(channels) {
        if (channels.isNotEmpty() && primaryChannel == null) {
            primaryChannel = channels.firstOrNull { it.id == initialPrimaryId } ?: channels.first()
            secondaryChannel = channels.firstOrNull { it.id == initialSecondaryId }
                ?: channels.getOrNull(1)
                ?: channels.first()
        }
    }

    LaunchedEffect(primaryChannel) {
        val ch = primaryChannel ?: return@LaunchedEffect
        playerA?.let {
            it.setMediaItem(playerManager.buildMediaItem(ch.streamUrl))
            it.prepare()
            it.playWhenReady = true
        }
    }

    LaunchedEffect(secondaryChannel) {
        val ch = secondaryChannel ?: return@LaunchedEffect
        playerB?.let {
            it.setMediaItem(playerManager.buildMediaItem(ch.streamUrl))
            it.prepare()
            it.playWhenReady = true
        }
    }

    LaunchedEffect(audioPane) {
        playerA?.volume = if (audioPane == 0) 1f else 0f
        playerB?.volume = if (audioPane == 1) 1f else 0f
    }

    DisposableEffect(Unit) {
        onDispose {
            playerA?.release()
            playerB?.release()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        topBar = {
            SaimoTopBar(
                title = "Multitela (2 Canais)",
                subtitle = capability.reason,
                onBack = onBack,
                actions = {
                    if (capability.supported) {
                        IconButton(onClick = {
                            val tmp = primaryChannel
                            primaryChannel = secondaryChannel
                            secondaryChannel = tmp
                            audioPane = if (audioPane == 0) 1 else 0
                        }) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = "Inverter telas")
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
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!capability.supported) {
                Surface(
                    color = AmberWarning.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AmberWarning)
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberWarning)
                        Text(
                            text = "${capability.reason} Para evitar travamentos, o modo multitela simultâneo foi desabilitado neste aparelho.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else if (channels.isEmpty()) {
                EmptyCatalogState(
                    title = "Sem canais ao vivo",
                    description = "Adicione uma lista com canais ao vivo para usar a reprodução simultânea em multitela."
                )
            } else {
                MultiScreenPane(
                    label = primaryChannel?.title ?: "Selecionar Canal 1",
                    player = playerA,
                    isAudioActive = audioPane == 0,
                    onSelectAudio = { audioPane = 0 },
                    onChangeChannel = { pickingForPane = 0 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(splitWeight.coerceIn(0.3f, 0.7f))
                )

                // Window ratio adjuster
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Proporção", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = splitWeight,
                        onValueChange = { splitWeight = it },
                        valueRange = 0.3f..0.7f,
                        modifier = Modifier.weight(1f)
                    )
                }

                MultiScreenPane(
                    label = secondaryChannel?.title ?: "Selecionar Canal 2",
                    player = playerB,
                    isAudioActive = audioPane == 1,
                    onSelectAudio = { audioPane = 1 },
                    onChangeChannel = { pickingForPane = 1 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight((1f - splitWeight).coerceIn(0.3f, 0.7f))
                )
            }
        }
    }

    pickingForPane?.let { paneIdx ->
        ModalBottomSheet(
            onDismissRequest = { pickingForPane = null },
            containerColor = GraphiteCard
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Escolher canal da Tela ${paneIdx + 1}", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(channels, key = { it.id }) { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (paneIdx == 0) primaryChannel = ch else secondaryChannel = ch
                                    pickingForPane = null
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.LiveTv, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(ch.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text(ch.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiScreenPane(
    label: String,
    player: ExoPlayer?,
    isAudioActive: Boolean,
    onSelectAudio: () -> Unit,
    onChangeChannel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
            .border(
                width = if (isAudioActive) 2.dp else 1.dp,
                color = if (isAudioActive) ElectricBlue else GraphiteOutline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onSelectAudio)
    ) {
        SaimoVideoSurface(
            player = player,
            aspectRatioMode = AspectRatioMode.FIT,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isAudioActive) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                contentDescription = if (isAudioActive) "Áudio ativo" else "Sem áudio",
                tint = if (isAudioActive) ElectricBlue else Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, color = Color.White, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Button(onClick = onChangeChannel) {
                Text("Trocar")
            }
        }
    }
}
