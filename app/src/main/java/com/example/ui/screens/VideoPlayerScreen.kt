package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.os.Build
import android.util.Rational
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AspectRatioMode
import com.example.ui.components.PlayerGestureOverlay
import com.example.ui.components.SaimoVideoSurface
import com.example.ui.components.TrackSelectionBottomSheet
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(
    mediaId: Long,
    autoLandscape: Boolean,
    isInPipMode: Boolean,
    onBack: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity

    var controlsVisible by remember { mutableStateOf(true) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(autoLandscape) }

    LaunchedEffect(mediaId) {
        viewModel.loadMedia(mediaId)
    }

    LaunchedEffect(autoLandscape) {
        if (autoLandscape) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            delay(4000L)
            controlsVisible = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            viewModel.saveProgressAndRelease(keepAlive = false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        SaimoVideoSurface(
            player = viewModel.exoPlayer,
            aspectRatioMode = state.aspectRatio,
            modifier = Modifier.fillMaxSize()
        )

        if (!isInPipMode) {
            PlayerGestureOverlay(onTap = { controlsVisible = !controlsVisible })
        }

        if (state.isBuffering) {
            CircularProgressIndicator(
                color = ElectricBlue,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (state.errorMessage != null && !state.isBuffering) {
            Surface(
                color = Color.Black.copy(alpha = 0.86f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(state.errorMessage!!, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { viewModel.retryPlayback() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tentar novamente")
                    }
                }
            }
        }

        // Skip Intro chip ONLY when real playlist/provider intro timestamps exist
        if (state.showSkipIntro && !isInPipMode) {
            Button(
                onClick = { viewModel.skipIntro() },
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 110.dp)
            ) {
                Text("Pular abertura")
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.84f)
                            )
                        )
                    )
                    .systemBarsPadding()
                    .padding(16.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.currentMedia?.title ?: "Reproduzindo",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        state.currentMedia?.seriesName?.let { series ->
                            Text(
                                text = "$series • T${state.currentMedia?.seasonNumber ?: 1}E${state.currentMedia?.episodeNumber ?: 1}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                        }
                    }
                    state.nextEpisode?.let { nextEp ->
                        TextButton(onClick = { viewModel.loadMedia(nextEp.id) }) {
                            Text("Próximo ep.", color = ElectricBlue)
                            Icon(Icons.Filled.SkipNext, contentDescription = null, tint = ElectricBlue)
                        }
                    }
                }

                // Center Transport Controls (-10s, Play/Pause, +10s)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    IconButton(onClick = { viewModel.seekBy(-10_000L) }, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Retroceder 10 segundos", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    IconButton(
                        onClick = { viewModel.togglePlayPause() },
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue.copy(alpha = 0.88f))
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pausar" else "Reproduzir",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    IconButton(onClick = { viewModel.seekBy(10_000L) }, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Filled.Forward10, contentDescription = "Avançar 10 segundos", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                }

                // Bottom Timeline & Advanced Actions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    val dur = state.durationMs.coerceAtLeast(1L)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(formatDurationMs(state.positionMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
                        Slider(
                            value = (state.positionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { frac -> viewModel.seekTo((frac * dur).toLong()) },
                            colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricBlue),
                            modifier = Modifier.weight(1f)
                        )
                        Text(formatDurationMs(state.durationMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            TextButton(onClick = { showSpeedMenu = true }) {
                                Icon(Icons.Filled.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${state.playbackSpeed}x", color = Color.White)
                            }
                            DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                    DropdownMenuItem(
                                        text = { Text("${spd}x") },
                                        onClick = {
                                            viewModel.setSpeed(spd)
                                            showSpeedMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        TextButton(onClick = { showAudioSheet = true }) {
                            Icon(Icons.Filled.Audiotrack, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Áudio", color = Color.White)
                        }

                        TextButton(onClick = { showSubtitleSheet = true }) {
                            Icon(Icons.Filled.Subtitles, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Legendas", color = Color.White)
                        }

                        TextButton(onClick = {
                            val all = AspectRatioMode.entries
                            val nextMode = all[(all.indexOf(state.aspectRatio) + 1) % all.size]
                            viewModel.setAspectRatio(nextMode)
                        }) {
                            Icon(Icons.Filled.AspectRatio, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(state.aspectRatio.label, color = Color.White)
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                            IconButton(onClick = {
                                val params = PictureInPictureParams.Builder()
                                    .setAspectRatio(Rational(16, 9))
                                    .build()
                                activity.enterPictureInPictureMode(params)
                            }) {
                                Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "Picture-in-Picture", tint = Color.White)
                            }
                        }

                        IconButton(onClick = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        }) {
                            Icon(Icons.Filled.Fullscreen, contentDescription = "Orientação", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showAudioSheet) {
        TrackSelectionBottomSheet(
            title = "Faixas de Áudio",
            tracks = state.audioTracks,
            allowDisable = false,
            onSelect = { option -> option?.let { viewModel.selectAudioTrack(it) } },
            onDismiss = { showAudioSheet = false }
        )
    }

    if (showSubtitleSheet) {
        TrackSelectionBottomSheet(
            title = "Legendas e Sincronização",
            tracks = state.subtitleTracks,
            allowDisable = true,
            subtitleDelayMs = state.subtitleDelayMs,
            onAdjustDelay = viewModel::adjustSubtitleDelay,
            onSelect = { viewModel.selectSubtitleTrack(it) },
            onDismiss = { showSubtitleSheet = false }
        )
    }
}
