package com.example.player

import android.content.Context
import android.media.MediaCodecList
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import com.example.domain.model.PlaybackQualityPref
import com.example.domain.model.TrackOption
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class DualDecoderCapability(
    val supported: Boolean,
    val maxAvcInstances: Int,
    val reason: String
)

@Singleton
class SaimoPlayerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    @OptIn(UnstableApi::class)
    fun createPlayer(
        qualityPref: PlaybackQualityPref = PlaybackQualityPref.AUTO,
        preferredAudioLang: String = "pt",
        preferredSubtitleLang: String = "pt",
        subtitlesEnabled: Boolean = false,
        lowMemoryMode: Boolean = false
    ): ExoPlayer {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                if (lowMemoryMode) 8_000 else 15_000,
                if (lowMemoryMode) 20_000 else 45_000,
                1_500,
                3_000
            )
            .build()

        val player = ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        val paramsBuilder = player.trackSelectionParameters.buildUpon()
            .setMaxVideoBitrate(qualityPref.maxBitrate)
            .setPreferredAudioLanguage(preferredAudioLang)
            .setPreferredTextLanguage(preferredSubtitleLang)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)

        player.trackSelectionParameters = paramsBuilder.build()
        return player
    }

    fun buildMediaItem(streamUrl: String, localFilePath: String? = null): MediaItem {
        val targetUri = if (!localFilePath.isNullOrBlank() && File(localFilePath).exists()) {
            Uri.fromFile(File(localFilePath))
        } else {
            Uri.parse(streamUrl)
        }
        val builder = MediaItem.Builder().setUri(targetUri)
        val lower = targetUri.toString().lowercase()
        when {
            lower.contains(".m3u8") -> builder.setMimeType(MimeTypes.APPLICATION_M3U8)
            lower.contains(".mpd") -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
        }
        return builder.build()
    }

    fun extractTracks(tracks: Tracks, trackType: Int): List<TrackOption> {
        val options = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { groupIdx, group ->
            if (group.type == trackType) {
                for (i in 0 until group.length) {
                    val format = group.getTrackFormat(i)
                    val lang = format.language?.uppercase()
                    val label = buildString {
                        append(format.label ?: lang ?: "Faixa ${options.size + 1}")
                        if (format.bitrate > 0 && trackType == C.TRACK_TYPE_AUDIO) {
                            append(" (${format.bitrate / 1000} kbps)")
                        }
                    }
                    options.add(
                        TrackOption(
                            groupIndex = groupIdx,
                            trackIndex = i,
                            label = label,
                            language = format.language,
                            isSelected = group.isTrackSelected(i)
                        )
                    )
                }
            }
        }
        return options
    }

    fun selectTrack(player: ExoPlayer, trackType: Int, option: TrackOption?) {
        val paramsBuilder = player.trackSelectionParameters.buildUpon()
        if (option == null) {
            paramsBuilder.setTrackTypeDisabled(trackType, true)
        } else {
            paramsBuilder.setTrackTypeDisabled(trackType, false)
            val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
            paramsBuilder.setOverrideForType(
                TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
            )
        }
        player.trackSelectionParameters = paramsBuilder.build()
    }

    fun setPlaybackSpeed(player: ExoPlayer, speed: Float) {
        player.playbackParameters = PlaybackParameters(speed.coerceIn(0.5f, 2.0f))
    }

    /**
     * Checks hardware/software video decoder concurrency limits on this Android device
     * before activating dual simultaneous streams in Multi-Screen mode.
     */
    fun checkDualDecoderCapability(): DualDecoderCapability {
        return runCatching {
            val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            var maxAvc = 1
            for (info in codecs) {
                if (info.isEncoder) continue
                if (info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, true) }) {
                    val caps = info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        maxAvc = maxOf(maxAvc, caps.maxSupportedInstances)
                    } else {
                        maxAvc = maxOf(maxAvc, 2)
                    }
                }
            }
            if (maxAvc >= 2) {
                DualDecoderCapability(
                    supported = true,
                    maxAvcInstances = maxAvc,
                    reason = "Dispositivo suporta até $maxAvc decodificações simultâneas."
                )
            } else {
                DualDecoderCapability(
                    supported = false,
                    maxAvcInstances = maxAvc,
                    reason = "O hardware de vídeo deste aparelho suporta apenas 1 decodificação simultânea (limite: $maxAvc)."
                )
            }
        }.getOrElse {
            DualDecoderCapability(
                supported = true,
                maxAvcInstances = 2,
                reason = "Capacidade padrão detectada."
            )
        }
    }
}
