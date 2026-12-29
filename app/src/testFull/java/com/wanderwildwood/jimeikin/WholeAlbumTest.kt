package com.wanderwildwood.jimeikin

import com.wanderwildwood.jimeikin.data.MusicBrainzParse
import com.wanderwildwood.jimeikin.data.MusicBrainzParse.Candidate
import com.wanderwildwood.jimeikin.data.MusicBrainzParse.Track
import com.wanderwildwood.jimeikin.ui.SongUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WholeAlbumTest {

    private fun candidate(id: String, count: Int, title: String = "Lantern Road", artist: String = "Ada Whitlock", status: String = "Official", kind: String = "Album", more: Int = 0, score: Int = 100) =
        Candidate(id, title, artist, score, count, status, kind, more)

    private fun row(id: String, title: String, seconds: Int?, track: Int, playable: Boolean = true) = WholeAlbum.Row(
        SongUiModel(id = id, title = title, artist = "Ada Whitlock", durationMillis = seconds?.times(1000L), trackNumber = track, discNumber = 1, album = "Lantern Road"),
        playable,
    )

    private fun release(vararg tracks: Track) = MusicBrainzParse.Release("r", "Lantern Road", "Ada Whitlock", 2004, tracks.toList())

    private val five = release(
        Track(1, 1, "Harbour", 200_000), Track(1, 2, "Breakwater", 210_000), Track(1, 3, "Shingle", 220_000),
        Track(1, 4, "Low Tide", 230_000), Track(1, 5, "Lamplight", 240_000),
    )

    @Test
    fun theAlbumsOwnLengthIsTheOneMostReleasesHave() {
        val all = listOf(candidate("deluxe", 40), candidate("a", 12), candidate("b", 12), candidate("c", 13), candidate("live", 20, more = 1), candidate("live2", 20, more = 1), candidate("live3", 20, more = 1))
        assertEquals("a", WholeAlbum.pick("Lantern Road", "Ada Whitlock", 9, all)?.id)
        assertNull("whole already", WholeAlbum.pick("Lantern Road", "Ada Whitlock", 12, all))
        assertNull("a longer edition is whole too", WholeAlbum.pick("Lantern Road (Deluxe Edition)", "Ada Whitlock", 20, all))
    }

    @Test
    fun anotherAlbumArtistOrKindIsNotTaken() {
        assertNull(WholeAlbum.pick("Lantern Road", "Ada Whitlock", 2, listOf(candidate("x", 10, artist = "Tomas Reyes"))))
        assertNull(WholeAlbum.pick("Lantern Road", "Ada Whitlock", 2, listOf(candidate("x", 10, title = "Lantern Road II"))))
        assertNull(WholeAlbum.pick("Lantern Road", "Ada Whitlock", 1, listOf(candidate("x", 3, kind = "Single"))))
        assertNull(WholeAlbum.pick("Lantern Road", "Ada Whitlock", 2, listOf(candidate("x", 10, status = "Bootleg"))))
        assertNull(WholeAlbum.pick("Lantern Road", "Ada Whitlock", 2, listOf(candidate("x", 10, score = 40))))
        assertNull(WholeAlbum.pick("Lantern Road", "Ada Whitlock", 2, emptyList()))
    }

    @Test
    fun missingSongsTakeTheirPlaces() {
        val rows = listOf(row("v2", "Breakwater", 211, 1), row("v5", "Lamplight (feat. Tomas Reyes)", 241, 2))
        val whole = WholeAlbum.lay(rows, five, "Lantern Road", "Ada Whitlock")!!
        assertEquals(listOf("Harbour", "Breakwater", "Shingle", "Low Tide", "Lamplight (feat. Tomas Reyes)"), whole.map { it.song.title })
        assertEquals(listOf(false, true, false, false, true), whole.map { it.playable })
        assertEquals(listOf(1, 2, 3, 4, 5), whole.map { it.song.trackNumber })
        assertEquals("v5", whole[4].song.id)
        assertEquals("3:20", whole[0].song.durationText)
        assertEquals("ids are apart", 5, whole.map { it.song.id }.toSet().size)
    }

    @Test
    fun aSongUnderAnotherTitleIsNotThereTwice() {
        val rows = listOf(row("v1", "Harbour", 200, 1), row("v2", "Breakwater", 210, 2), row("v3", "Kiesel", 220, 3), row("v4", "Low Tide", 230, 4))
        val whole = WholeAlbum.lay(rows, five, "Lantern Road", "Ada Whitlock")!!
        assertEquals(listOf("Harbour", "Breakwater", "Kiesel", "Low Tide", "Lamplight"), whole.map { it.song.title })
        assertEquals(5, whole.size)
    }

    @Test
    fun aReleaseThatDoesNotFitIsLeftAlone() {
        assertNull(WholeAlbum.lay(listOf(row("a", "Elsewhere", 100, 1), row("b", "Harbour", 200, 2)), five, "Lantern Road", "Ada Whitlock"))
        assertNull(WholeAlbum.lay(emptyList(), five, "Lantern Road", "Ada Whitlock"))
        assertNull("a length far off is another recording", WholeAlbum.lay(listOf(row("a", "Harbour", 400, 1)), five, "Lantern Road", "Ada Whitlock"))
    }

    @Test
    fun aRowWithNoPlaceComesLast() {
        val rows = listOf(row("v1", "Harbour", 200, 1), row("x", "Encore", 555, 2), row("v2", "Breakwater", 210, 3), row("v3", "Shingle", 220, 4), row("v4", "Low Tide", 230, 5))
        val whole = WholeAlbum.lay(rows, five, "Lantern Road", "Ada Whitlock")!!
        assertEquals("Encore", whole.last().song.title)
        assertNull(whole.last().song.trackNumber)
        assertEquals(6, whole.size)
    }

    @Test
    fun onlyTheSameRecordingFillsAGap() {
        val gap = WholeAlbum.missing("Harbour", "Ada Whitlock", 200_000, 1, 1, "Lantern Road")
        fun found(title: String, artist: String, seconds: Int?) = InnertubeSongResult("v", title, artist, null, seconds?.times(1000L))
        assertTrue(WholeAlbum.isSame(gap, found("Harbour (2011 Remaster)", "Ada Whitlock", 203)))
        assertFalse(WholeAlbum.isSame(gap, found("Harbour (Live)", "Ada Whitlock", 200)))
        assertFalse(WholeAlbum.isSame(gap, found("Harbour", "Tomas Reyes", 200)))
        assertFalse(WholeAlbum.isSame(gap, found("Harbour", "Ada Whitlock", 260)))
    }

    @Test
    fun theSearchAnswerIsReadWithItsKind() {
        val json = """{"releases":[{"id":"a","title":"Lantern Road","score":100,"status":"Official","track-count":12,
            "artist-credit":[{"name":"Ada Whitlock"}],"release-group":{"primary-type":"Album","secondary-types":["Live"]}},
            {"id":"b","title":"Lantern Road","score":90,"track-count":3}]}"""
        val (a, b) = MusicBrainzParse.candidates(json)
        assertEquals(listOf("Official", "Album", 1), listOf(a.status, a.kind, a.moreKinds))
        assertEquals(listOf("", "", 0), listOf(b.status, b.kind, b.moreKinds))
    }
}
