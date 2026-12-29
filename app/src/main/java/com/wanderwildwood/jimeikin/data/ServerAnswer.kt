package com.wanderwildwood.jimeikin.data

import com.wanderwildwood.jimeikin.R

/**
 * What to say when a music server answers with a web status instead of music. The number
 * means nothing to most people, so each kind is told apart by what can be done about it.
 */
fun serverAnswerMessage(status: Int): Int = when (status) {
    401 -> R.string.service_subsonic_login_refused
    403 -> R.string.service_subsonic_not_allowed
    in 300..399, 404, 405, 410 -> R.string.service_server_not_there
    in 500..599 -> R.string.service_server_trouble
    else -> R.string.service_server_could_not
}

/** The same for one song being downloaded, where "not found" is the song and not the server. */
fun downloadAnswerMessage(status: Int): Int = when (status) {
    404, 410 -> R.string.service_server_song_gone
    else -> serverAnswerMessage(status)
}
