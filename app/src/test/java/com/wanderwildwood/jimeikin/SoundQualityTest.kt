package com.wanderwildwood.jimeikin

import androidx.media3.common.Format
import com.wanderwildwood.jimeikin.playback.SoundQuality
import com.wanderwildwood.jimeikin.playback.TrueMp3Rate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SoundQualityTest {
    @Test
    fun `a station says its format and its rate`() {
        assertEquals(SoundQuality("MP3", 128), SoundQuality.of("audio/mpeg", 128_000))
        assertEquals(SoundQuality("AAC", 64), SoundQuality.of("audio/mp4a-latm", 64_000))
    }

    @Test
    fun `an uneven rate is rounded`() {
        assertEquals(SoundQuality("MP3", 246), SoundQuality.of("audio/mpeg", 245_720))
    }

    @Test
    fun `without a rate only the format is said`() {
        assertEquals(SoundQuality("AAC", null), SoundQuality.of("audio/mp4a-latm", Format.NO_VALUE))
        assertEquals(SoundQuality("Opus", null), SoundQuality.of("audio/opus", 0))
    }

    @Test
    fun `sound kept whole has no rate worth naming`() {
        assertEquals(SoundQuality("FLAC", null), SoundQuality.of("audio/flac", 900_000))
    }

    @Test
    fun `a format without a common name says nothing`() {
        assertNull(SoundQuality.of("audio/x-unknown", 128_000))
        assertNull(SoundQuality.of(null, 128_000))
    }

    @Test
    fun `the usual rate comes before the highest, which stands in when it is all there is`() {
        assertEquals(SoundQuality("MP3", 192), SoundQuality.of("audio/mpeg", 192_000, 320_000))
        assertEquals(SoundQuality("MP3", 320), SoundQuality.of("audio/mpeg", Format.NO_VALUE, 320_000))
    }

    @Test
    fun `an MP3 of a variable rate says what the whole song comes to`() {
        // 90 seconds in 359,224 bytes, whose first frame says 56 kbps.
        assertEquals(31_931, TrueMp3Rate.trueRate(56_000, 359_224, 90_000_000))
    }

    @Test
    fun `a steady rate stays as it is written, a few bytes of tags or not`() {
        assertEquals(192_000, TrueMp3Rate.trueRate(192_000, 2_161_794, 90_000_000))
    }

    @Test
    fun `a station has no length and keeps its rate`() {
        assertEquals(128_000, TrueMp3Rate.trueRate(128_000, -1, 90_000_000))
        assertEquals(128_000, TrueMp3Rate.trueRate(128_000, 5_000, androidx.media3.common.C.TIME_UNSET))
    }
}
