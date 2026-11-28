package com.wanderwildwood.jimeikin

import androidx.media3.common.Player
import com.wanderwildwood.jimeikin.playback.ExternalStop
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalStopTest {

    private val own = "com.wanderwildwood.jimeikin"
    private val launcher = "com.mudita.launcher2"

    @Test
    fun `a launcher's stop while playing is refused`() {
        assertTrue(ExternalStop.refused(Player.COMMAND_STOP, true, own, launcher))
    }

    @Test
    fun `the app's own stop is let through`() {
        assertFalse(ExternalStop.refused(Player.COMMAND_STOP, true, own, own))
    }

    @Test
    fun `an external stop while nothing is playing is let through`() {
        assertFalse(ExternalStop.refused(Player.COMMAND_STOP, false, own, launcher))
    }

    @Test
    fun `a stop with no package is refused while playing`() {
        assertTrue(ExternalStop.refused(Player.COMMAND_STOP, true, own, null))
    }

    @Test
    fun `every other command is let through`() {
        assertFalse(ExternalStop.refused(Player.COMMAND_PLAY_PAUSE, true, own, launcher))
        assertFalse(ExternalStop.refused(Player.COMMAND_SEEK_TO_NEXT, true, own, launcher))
        assertFalse(ExternalStop.refused(Player.COMMAND_SET_MEDIA_ITEM, true, own, launcher))
    }
}
