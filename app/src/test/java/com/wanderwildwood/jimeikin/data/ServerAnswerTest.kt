package com.wanderwildwood.jimeikin.data

import com.wanderwildwood.jimeikin.R
import org.junit.Assert.assertEquals
import org.junit.Test

class ServerAnswerTest {
    @Test fun aWrongAddressSaysSo() {
        assertEquals(R.string.service_server_not_there, serverAnswerMessage(404))
        assertEquals(R.string.service_server_not_there, serverAnswerMessage(302))
    }

    @Test fun signInAndPermissionKeepTheirOwnWords() {
        assertEquals(R.string.service_subsonic_login_refused, serverAnswerMessage(401))
        assertEquals(R.string.service_subsonic_not_allowed, serverAnswerMessage(403))
    }

    @Test fun theRestIsTheServersTrouble() {
        assertEquals(R.string.service_server_trouble, serverAnswerMessage(502))
        assertEquals(R.string.service_server_could_not, serverAnswerMessage(429))
    }

    @Test fun aMissingSongIsNotAMissingServer() {
        assertEquals(R.string.service_server_song_gone, downloadAnswerMessage(404))
        assertEquals(R.string.service_server_trouble, downloadAnswerMessage(500))
    }
}
