package com.wanderwildwood.jimeikin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Id3YearTest {
    private fun size(n: Int) = byteArrayOf((n shr 21 and 127).toByte(), (n shr 14 and 127).toByte(), (n shr 7 and 127).toByte(), (n and 127).toByte())
    private fun frame(name: String, body: ByteArray) = name.toByteArray() + size(body.size) + ByteArray(2) + body
    private fun text(name: String, value: String) = frame(name, byteArrayOf(3) + value.toByteArray())
    private fun tag(vararg frames: ByteArray, version: Int = 4, flags: Int = 0): ByteArray {
        val body = frames.fold(ByteArray(0)) { all, f -> all + f }
        return "ID3".toByteArray() + byteArrayOf(version.toByte(), 0, flags.toByte()) + size(body.size) + body
    }
    private fun year(bytes: ByteArray) = Id3Year.read(bytes.inputStream())

    @Test
    fun aYearOrTheYearOfADateIsRead() {
        assertEquals(1998, year(tag(text("TIT2", "First Light"), text("TDRC", "1998"))))
        assertEquals(2004, year(tag(text("TDRC", "2004-05-03"))))
        assertEquals(1987, year(tag(frame("TDRC", byteArrayOf(1) + "1987".toByteArray(Charsets.UTF_16)))))
    }

    @Test
    fun aCoverBeforeItIsSteppedOver() {
        assertEquals(1975, year(tag(frame("APIC", ByteArray(300_000) { 7 }), text("TDRC", "1975"))))
    }

    @Test
    fun anExtraHeaderIsSteppedOver() {
        assertEquals(1975, year(tag(size(6) + byteArrayOf(1, 0), text("TDRC", "1975"), flags = 0x40)))
    }

    @Test
    fun noneIsReadWhereNoneIsGiven() {
        assertNull(year(ByteArray(0)))
        assertNull(year("not a tag at all, only sound".toByteArray()))
        assertNull(year(tag(text("TIT2", "First Light"), ByteArray(200))))
        assertNull(year(tag(text("TDRC", ""))))
        assertNull(year(tag(text("TDRC", "soon"))))
        assertNull(year(tag(text("TDRC", "1998")).copyOf(24)))
        // Android reads the older kinds of tag itself.
        assertNull(year(tag(text("TYER", "1998"), version = 3)))
    }
}
