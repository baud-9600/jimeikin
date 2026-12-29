package com.wanderwildwood.jimeikin.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.ForwardingExtractorOutput
import androidx.media3.extractor.ForwardingTrackOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SniffFailure
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.extractor.text.SubtitleParser

/**
 * The player's own readers, with one thing put right: for an MP3 of a variable rate the player
 * reports the rate of its first frame, which says nothing about the song. Here it is the whole
 * file over its whole length instead. Nothing about how a song plays is changed.
 */
class TrueMp3Rate(private val inner: ExtractorsFactory = DefaultExtractorsFactory()) : ExtractorsFactory {
    override fun createExtractors(): Array<Extractor> = read(inner.createExtractors())

    override fun createExtractors(uri: Uri, responseHeaders: Map<String, List<String>>): Array<Extractor> =
        read(inner.createExtractors(uri, responseHeaders))

    override fun setSubtitleParserFactory(subtitleParserFactory: SubtitleParser.Factory): ExtractorsFactory {
        inner.setSubtitleParserFactory(subtitleParserFactory)
        return this
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun experimentalSetTextTrackTranscodingEnabled(textTrackTranscodingEnabled: Boolean): ExtractorsFactory {
        inner.experimentalSetTextTrackTranscodingEnabled(textTrackTranscodingEnabled)
        return this
    }

    override fun experimentalSetCodecsToParseWithinGopSampleDependencies(codecsToParseWithinGopSampleDependencies: Int): ExtractorsFactory {
        inner.experimentalSetCodecsToParseWithinGopSampleDependencies(codecsToParseWithinGopSampleDependencies)
        return this
    }

    private fun read(extractors: Array<Extractor>): Array<Extractor> =
        Array(extractors.size) { i -> extractors[i].let { if (it is Mp3Extractor) Mp3(it) else it } }

    private class Mp3(private val inner: Extractor) : Extractor {
        private var length = C.LENGTH_UNSET.toLong()
        private var start = 0L
        private var durationUs = C.TIME_UNSET
        private var input: ExtractorInput? = null

        override fun sniff(input: ExtractorInput): Boolean = inner.sniff(input)

        override fun getSniffFailureDetails(): List<SniffFailure> = inner.sniffFailureDetails

        override fun init(output: ExtractorOutput) = inner.init(object : ForwardingExtractorOutput(output) {
            // The length of the song is told just before its format is.
            override fun seekMap(seekMap: SeekMap) {
                durationUs = seekMap.durationUs
                input?.let { length = it.length; start = it.position }
                super.seekMap(seekMap)
            }

            override fun track(id: Int, type: Int): TrackOutput = object : ForwardingTrackOutput(super.track(id, type)) {
                override fun format(format: Format) {
                    val rate = trueRate(format.averageBitrate, length - start, durationUs)
                    super.format(if (rate == format.averageBitrate) format else format.buildUpon().setAverageBitrate(rate).build())
                }
            }
        })

        override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
            this.input = input
            try {
                return inner.read(input, seekPosition)
            } finally {
                this.input = null
            }
        }

        override fun seek(position: Long, timeUs: Long) = inner.seek(position, timeUs)

        override fun release() = inner.release()

        // The player asks what is underneath, to treat an MP3 station as one.
        override fun getUnderlyingImplementation(): Extractor = inner.underlyingImplementation
    }

    companion object {
        /**
         * The [reported] rate, or what [bytes] over [durationUs] comes to where the two are far
         * apart. Close together they are the same steady rate, and the reported one is exact.
         * A station has no length, and keeps what it reports.
         */
        fun trueRate(reported: Int, bytes: Long, durationUs: Long): Int {
            if (bytes <= 0 || durationUs <= 0) return reported
            val real = bytes * 8.0 * 1_000_000 / durationUs
            return if (reported > 0 && kotlin.math.abs(real - reported) < reported * 0.03) reported else real.toInt()
        }
    }
}
