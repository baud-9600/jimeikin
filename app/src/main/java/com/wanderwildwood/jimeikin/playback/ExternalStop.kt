package com.wanderwildwood.jimeikin.playback

import androidx.media3.common.Player

/**
 * Whether a controller's stop is refused so a running playback plays on.
 *
 * A launcher can hold a MediaController and send stop() while this app is in the background:
 * Kalm Launcher on MuditaOS 2.0 did exactly that as its own music player took over the media
 * notification, which stopped playback on Home and on the lock screen
 * (wanderwildwood/jimeikin#12). A stop therefore only counts from this app itself - its screen
 * and its media notification, which Media3 reports under this app's package.
 *
 * A real Stop key is not a controller command: Media3 reports it as a media button, and the
 * service stops the player there, so a headset or a car that sends one still stops the music.
 */
internal object ExternalStop {

    /**
     * [command] is a [Player.Command], [playWhenReady] the player's intent to play, and
     * [controllerPackage] the package of the app that sent it.
     */
    fun refused(
        command: Int,
        playWhenReady: Boolean,
        ownPackage: String,
        controllerPackage: String?,
    ): Boolean = command == Player.COMMAND_STOP && playWhenReady && controllerPackage != ownPackage
}
