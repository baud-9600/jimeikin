package com.wanderwildwood.jimeikin.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayableFileTest {
    @Test fun aFileThatCannotBeTakenApartIsNotASong() {
        assertTrue(isNotMusic(readable = true, trackTypes = null))
        assertTrue(isNotMusic(readable = true, trackTypes = emptyList()))
    }

    @Test fun aFileWithNoSoundIsNotASong() {
        assertTrue(isNotMusic(readable = true, trackTypes = listOf("video/avc")))
    }

    @Test fun anythingWithSoundStays() {
        assertFalse(isNotMusic(readable = true, trackTypes = listOf("audio/mpeg")))
        assertFalse(isNotMusic(readable = true, trackTypes = listOf("video/avc", "audio/mp4a-latm")))
    }

    @Test fun aFileThatCouldNotBeReadStays() {
        assertFalse(isNotMusic(readable = false, trackTypes = null))
    }
}
