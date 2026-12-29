package com.wanderwildwood.jimeikin

import com.wanderwildwood.jimeikin.data.ArtistNames
import com.wanderwildwood.jimeikin.data.MusicBrainzMatcher
import com.wanderwildwood.jimeikin.data.MusicBrainzParse
import com.wanderwildwood.jimeikin.ui.SongUiModel
import kotlin.math.abs

/**
 * An album as it was released, laid over what YouTube Music lists of it. YouTube often has only
 * some of an album's songs, or has a row for one it will not play; MusicBrainz has the whole
 * track list. Pure, for tests.
 */
object WholeAlbum {

    /** A song of the album: one YouTube has ([playable]), or only its place, title and length. */
    data class Row(val song: SongUiModel, val playable: Boolean)

    /** How far apart two lengths of the same recording may be. */
    private const val LENGTH_SLACK_MS = 10_000L
    private const val SAME_LENGTH_MS = 2_000L

    fun query(title: String, artist: String): String =
        "release:" + phrase(MusicBrainzMatcher.plainTitle(title)) + " AND artist:" + phrase(artist)

    private fun phrase(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    /**
     * The release to read the track list from, or null when there is nothing to add.
     *
     * An album has many releases, with bonus discs and without. The number of songs most of them
     * have is taken as the album's own, so a reissue with forty songs does not put thirty gray
     * rows under a whole album; where YouTube lists that many ([have]) or more, it is whole.
     */
    fun pick(title: String, artist: String, have: Int, candidates: List<MusicBrainzParse.Candidate>): MusicBrainzParse.Candidate? {
        val titleKey = ArtistNames.key(MusicBrainzMatcher.plainTitle(title))
        val official = candidates.filter {
            it.trackCount > 0 && it.score >= 80 &&
                (it.status.isEmpty() || it.status == "Official") &&
                (it.kind.isEmpty() || it.kind == "Album") &&
                ArtistNames.key(MusicBrainzMatcher.plainTitle(it.title)) == titleKey &&
                sameArtist(artist, it.artist)
        }
        val plain = official.filter { it.moreKinds == 0 }.ifEmpty { official }
        val counts = plain.groupingBy { it.trackCount }.eachCount()
        val most = counts.values.maxOrNull() ?: return null
        val whole = counts.filterValues { it == most }.keys.min()
        if (have >= whole) return null
        return plain.filter { it.trackCount == whole }.maxByOrNull { it.score }
    }

    /**
     * [rows] in the release's order with the songs between them, or null when the release is not
     * this album: at least four in five of the rows must find their place on it. A row that
     * finds none goes after the rest.
     */
    fun lay(rows: List<Row>, release: MusicBrainzParse.Release, albumTitle: String, albumArtist: String): List<Row>? {
        if (rows.isEmpty()) return null
        val placed = mutableMapOf<Int, Row>()
        val left = rows.toMutableList()
        fun place(fits: (SongUiModel, MusicBrainzParse.Track) -> Boolean, onlyOne: Boolean = false) {
            val rest = left.toList()
            for (row in rest) {
                val free = release.tracks.indices.filter { it !in placed && fits(row.song, release.tracks[it]) }
                if (free.isEmpty() || (onlyOne && free.size > 1)) continue
                val at = free.minBy { apart(row.song.durationMillis, release.tracks[it].lengthMillis) ?: Long.MAX_VALUE }
                placed[at] = row
                left.remove(row)
            }
        }
        place({ song, track -> near(song.durationMillis, track.lengthMillis) && titleKey(song.title) == titleKey(track.title) })
        place({ song, track -> near(song.durationMillis, track.lengthMillis) && sameStart(song.title, track.title) })
        // The same song under another title, told by its length: without this it would be there
        // twice, once to play and once in gray.
        place({ song, track -> (apart(song.durationMillis, track.lengthMillis) ?: Long.MAX_VALUE) <= SAME_LENGTH_MS }, onlyOne = true)
        if (placed.size * 5 < rows.size * 4) return null

        val whole = release.tracks.mapIndexed { i, track ->
            placed[i]?.let { it.copy(song = it.song.copy(discNumber = track.disc, trackNumber = track.position)) }
                ?: Row(missing(track.title, track.artist.ifBlank { albumArtist }, track.lengthMillis, track.disc, track.position, albumTitle), playable = false)
        }
        val lastDisc = release.tracks.maxOf { it.disc }
        return whole + left.map { it.copy(song = it.song.copy(discNumber = lastDisc, trackNumber = null)) }
    }

    /** A song the album has and YouTube does not: enough to show, and nothing to play. */
    fun missing(title: String, artist: String, lengthMillis: Long?, disc: Int, position: Int, album: String) = SongUiModel(
        id = "missing:$disc:$position",
        title = title,
        artist = artist,
        durationText = formatDurationMillis(lengthMillis),
        durationMillis = lengthMillis,
        discNumber = disc,
        trackNumber = position,
        sourceType = "ONLINE_SEARCH",
        audioUri = null,
        album = album,
    )

    /** Whether [found], from a search, is the missing song: its title, its artist and its length. */
    internal fun isSame(missing: SongUiModel, found: InnertubeSongResult): Boolean =
        titleKey(missing.title).isNotEmpty() &&
            titleKey(missing.title) == titleKey(found.title) &&
            sameArtist(missing.artist, found.artist) &&
            near(missing.durationMillis, found.durationMillis)

    private fun titleKey(title: String) = ArtistNames.key(MusicBrainzMatcher.plainTitle(title))

    private val IN_BRACKETS = Regex("""\s*[(\[][^)\]]*[)\]]""")

    /** "Lantern Road (feat. Tomas Reyes)" and "Lantern Road": one is the other and a little more. */
    private fun sameStart(a: String, b: String): Boolean {
        val short = ArtistNames.key(a.replace(IN_BRACKETS, ""))
        val other = ArtistNames.key(b.replace(IN_BRACKETS, ""))
        return short.isNotEmpty() && short == other
    }

    private fun sameArtist(ours: String, theirs: String): Boolean {
        val key = ArtistNames.artistKey(ours)
        if (key.isEmpty()) return false
        return ArtistNames.artistKey(theirs) == key ||
            ArtistNames.collaborators(theirs).any { ArtistNames.artistKey(it) == key } ||
            ArtistNames.collaborators(ours).any { ArtistNames.artistKey(it) == ArtistNames.artistKey(theirs) }
    }

    private fun apart(a: Long?, b: Long?): Long? = if (a == null || b == null) null else abs(a - b)

    private fun near(a: Long?, b: Long?): Boolean = apart(a, b)?.let { it <= LENGTH_SLACK_MS } ?: true
}
