package com.wanderwildwood.jimeikin.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri

/**
 * Whether a file with a music name is not music at all: it was read, and either it could not
 * be taken apart ([trackTypes] null) or nothing in it is sound. A file that could not be
 * read, from a card pulled mid-scan say, is never taken for that. Missing tags say nothing.
 */
fun isNotMusic(readable: Boolean, trackTypes: List<String>?): Boolean =
    readable && (trackTypes == null || trackTypes.none { it.startsWith("audio/") })

/**
 * [isNotMusic] for a file on the phone. Opens it twice, so it is asked only about a file the
 * tag reader could not make a song of.
 */
fun isNotMusicFile(context: Context, uri: Uri): Boolean {
    // An empty file reads fine and has nothing in it.
    val readable = try {
        context.contentResolver.openInputStream(uri)?.use { it.read(); true } ?: false
    } catch (_: Exception) {
        false
    }
    if (!readable) return false
    val extractor = MediaExtractor()
    val types = try {
        extractor.setDataSource(context, uri, null)
        (0 until extractor.trackCount).mapNotNull { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) }
    } catch (_: Exception) {
        null
    } finally {
        extractor.release()
    }
    return isNotMusic(readable, types)
}
