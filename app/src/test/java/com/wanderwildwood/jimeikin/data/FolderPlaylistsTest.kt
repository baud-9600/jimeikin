package com.wanderwildwood.jimeikin.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPlaylistsTest {

    private val card = "content://com.android.externalstorage.documents/tree/1A2B-3C4D%3AMusic"
    private val phone = "content://com.android.externalstorage.documents/tree/primary%3AMusic"

    private fun songs(tree: String, vararg paths: String) =
        paths.associateBy { "$tree/document/${it.hashCode()}" }

    private fun plan(songs: Map<String, String>) = FolderPlaylists.plan(songs) { "Music" }

    private fun Map<String, String>.at(vararg paths: String) = paths.map { p -> entries.single { it.value == p }.key }

    @Test
    fun eachFolderWithSongsIsAPlaylistInFileNameOrder() {
        val s = songs(card, "Road/10 Far.mp3", "Road/2 Near.mp3", "Road/1 Start.mp3", "Evening/b.flac", "Evening/A.flac")
        val folders = plan(s)
        assertEquals(listOf("Evening", "Road"), folders.map { it.name })
        assertEquals(s.at("Evening/A.flac", "Evening/b.flac"), folders[0].songIds)
        assertEquals(s.at("Road/1 Start.mp3", "Road/2 Near.mp3", "Road/10 Far.mp3"), folders[1].songIds)
    }

    @Test
    fun aFolderHoldingOnlyFoldersIsNotOne() {
        assertEquals(listOf("Lantern"), plan(songs(card, "Mara Quill/Lantern/1.mp3")).map { it.name })
    }

    @Test
    fun looseSongsGoUnderTheChosenFoldersName() {
        assertEquals(listOf("Music"), plan(songs(card, "loose.mp3")).map { it.name })
    }

    @Test
    fun namesThatSayTooLittleCarryTheFolderAbove() {
        val names = plan(
            songs(card, "Mara Quill/Live/1.mp3", "Otto Fern/Live/1.mp3", "Lantern/CD1/1.mp3", "Lantern/CD2/1.mp3"),
        ).map { it.name }
        assertEquals(listOf("Lantern / CD1", "Lantern / CD2", "Mara Quill / Live", "Otto Fern / Live"), names)
    }

    @Test
    fun theSameFolderOnPhoneAndCardIsTwoPlaylists() {
        val folders = plan(songs(card, "Road/1.mp3") + songs(phone, "Road/1.mp3"))
        assertEquals(2, folders.map { it.id }.toSet().size)
        // The same id at the next scan, and one a screen's route can carry.
        assertEquals(folders.map { it.id }, plan(songs(card, "Road/1.mp3") + songs(phone, "Road/1.mp3")).map { it.id })
        folders.forEach { assertTrue(it.id, Regex("FOLDER:[0-9a-f]+:[0-9a-f]+").matches(it.id)) }
        assertNotEquals(folders[0].id.substringBeforeLast(':'), folders[1].id.substringBeforeLast(':'))
    }

    @Test
    fun aSongNotFromAChosenFolderMakesNoPlaylist() {
        assertEquals(emptyList<FolderPlaylists.Folder>(), plan(mapOf("file:///x/a.m4a" to "x/a.m4a")))
    }

    @Test
    fun aPlaylistFollowsItsFolderAndKeepsAnOrderGivenOnThePhone() {
        // Left as it was: a song new to the folder takes its place among the others.
        assertEquals(listOf("a", "b", "c"), FolderPlaylists.merge(listOf("a", "c"), listOf("a", "b", "c")))
        // Rearranged: what is new comes last.
        assertEquals(listOf("c", "a", "b"), FolderPlaylists.merge(listOf("c", "a"), listOf("a", "b", "c")))
        // A song put in from elsewhere stays.
        assertEquals(listOf("a", "x", "b"), FolderPlaylists.merge(listOf("a", "x"), listOf("a", "b")))
    }

    @Test
    fun longNumbersInNamesDoNotStopTheSort() {
        val long = "9".repeat(40)
        assertEquals(listOf("2", long), listOf(long, "2").sortedWith(FolderPlaylists.NATURAL))
    }

    @Test
    fun theBackupLeavesThemOut() {
        assertFalse(LibraryBackup.isOwn(plan(songs(card, "Road/1.mp3")).single().id))
    }
}
