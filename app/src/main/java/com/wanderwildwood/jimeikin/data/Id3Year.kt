package com.wanderwildwood.jimeikin.data

import java.io.InputStream

/**
 * The year an MP3 with the newest kind of tag (ID3 version 2.4) gives.
 *
 * That tag keeps its year in a frame of its own, TDRC, which Android 12 does not look at: an
 * album tagged that way had no year in any list. Only the start of the file is read, up to
 * the frame, and a cover on the way is stepped over.
 */
internal object Id3Year {
    fun read(input: InputStream): Int? {
        val head = input.exactly(10) ?: return null
        if (String(head, 0, 3, Charsets.ISO_8859_1) != "ID3" || head[3].toInt() != 4) return null
        var left = size(head, 6)
        // An extra header, which gives its own length with itself counted.
        if (head[5].toInt() and 0x40 != 0) {
            val extra = size(input.exactly(4) ?: return null, 0)
            if (extra < 4 || !input.pass(extra - 4L)) return null
            left -= extra
        }
        while (left > 10) {
            val frame = input.exactly(10) ?: return null
            val name = String(frame, 0, 4, Charsets.ISO_8859_1)
            if (!name.all { it in 'A'..'Z' || it in '0'..'9' }) return null
            val length = size(frame, 4)
            left -= 10 + length
            if (left < 0) return null
            if (name == "TDRC" && length in 1..100) {
                // The digits are the same bytes in every text form a tag allows, but for the
                // empty ones two of those put between them.
                val digits = (input.exactly(length) ?: return null).drop(1)
                    .map { it.toInt().toChar() }.filter { it in ' '..'~' }.joinToString("")
                return digits.trim().take(4).takeIf { it.length == 4 }?.toIntOrNull()?.takeIf { it > 0 }
            }
            if (!input.pass(length.toLong())) return null
        }
        return null
    }

    /** Four bytes of seven bits each, as this tag writes a length. */
    private fun size(bytes: ByteArray, at: Int): Int =
        (0 until 4).fold(0) { sum, i -> (sum shl 7) or (bytes[at + i].toInt() and 0x7F) }

    private fun InputStream.exactly(count: Int): ByteArray? {
        val bytes = ByteArray(count)
        var got = 0
        while (got < count) {
            val n = read(bytes, got, count - got)
            if (n < 0) return null
            got += n
        }
        return bytes
    }

    private fun InputStream.pass(count: Long): Boolean {
        var left = count
        while (left > 0) {
            val n = skip(left)
            if (n > 0) left -= n else if (read() < 0) return false else left--
        }
        return true
    }
}
