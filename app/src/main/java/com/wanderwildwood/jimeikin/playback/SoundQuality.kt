package com.wanderwildwood.jimeikin.playback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.Tracks

/**
 * What the sound being played is made of: the name listeners know the format by, and its rate
 * where the file, the server or the station says one.
 */
data class SoundQuality(val format: String, val kbps: Int?) {
    companion object {
        /** Sound kept whole. Its rate only says how well it packed, so it is not named. */
        private val WHOLE = setOf("FLAC", "ALAC", "WAV")

        /**
         * [mimeType] and its rates as the player reports them; null when it is a format without a
         * common name. The [usual] rate comes before the [highest]: it is what the ear gets.
         */
        fun of(mimeType: String?, usual: Int, highest: Int = Format.NO_VALUE): SoundQuality? {
            val name = when (mimeType) {
                "audio/mpeg" -> "MP3"
                "audio/mpeg-L1", "audio/mpeg-L2" -> "MP2"
                "audio/mp4a-latm" -> "AAC"
                "audio/opus" -> "Opus"
                "audio/vorbis" -> "Vorbis"
                "audio/flac" -> "FLAC"
                "audio/alac" -> "ALAC"
                "audio/raw" -> "WAV"
                "audio/ac3" -> "AC-3"
                "audio/eac3", "audio/eac3-joc" -> "E-AC-3"
                else -> return null
            }
            val rate = if (usual > 0) usual else highest
            val kbps = ((rate.toLong() + 500) / 1000).toInt()
            return SoundQuality(name, kbps.takeIf { it > 0 && name !in WHOLE })
        }

        /** The sound track that is playing out of [tracks], or null before one is known. */
        fun of(tracks: Tracks): SoundQuality? {
            for (group in tracks.groups) {
                if (group.type != C.TRACK_TYPE_AUDIO) continue
                for (i in 0 until group.length) {
                    if (!group.isTrackSelected(i)) continue
                    val format = group.getTrackFormat(i)
                    return of(format.sampleMimeType, format.averageBitrate, format.peakBitrate)
                }
            }
            return null
        }
    }
}

/** The quality of what [player] plays, for as long as that is the song [mediaId]. */
@Composable
fun soundQualityOf(player: Player?, mediaId: String): SoundQuality? {
    fun now() = player?.takeIf { it.currentMediaItem?.mediaId == mediaId }?.let { SoundQuality.of(it.currentTracks) }
    var quality by remember(player, mediaId) { mutableStateOf(now()) }
    DisposableEffect(player, mediaId) {
        quality = now()
        val follow = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                quality = now()
            }
        }
        player?.addListener(follow)
        onDispose { player?.removeListener(follow) }
    }
    return quality
}
