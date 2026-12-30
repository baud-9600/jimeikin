package com.wanderwildwood.jimeikin.data

import android.content.Context
import androidx.core.content.edit
import java.security.MessageDigest

/**
 * Settings, "Folders as playlists": each folder with songs in it, inside the chosen music
 * folders, is a playlist too. For music already sorted into folders on a computer or a card.
 *
 * The files are never touched. A playlist follows its folder at every scan, and between changes
 * to the folder is left as it stands, so a new name or order given on the phone is kept, and one
 * deleted there stays away until the switch is turned off and on again.
 */
object FolderPlaylists {

    const val PREFIX = "FOLDER:"

    /** One folder's playlist: its songs in the order a file manager lists them. */
    data class Folder(val id: String, val name: String, val songIds: List<String>)

    /**
     * The folders holding [pathBySongId]'s songs, each song's path being the one inside its
     * chosen folder, by name. [rootName] names a chosen folder with songs lying loose in it.
     */
    fun plan(pathBySongId: Map<String, String>, rootName: (tree: String) -> String): List<Folder> {
        class Found(val tree: String, val directory: List<String>, val songs: List<String>)

        val found = pathBySongId.entries
            .mapNotNull { (song, path) -> MusicFolderSongs.treeOf(song)?.let { Triple(it, path, song) } }
            .groupBy { (tree, path, _) -> tree to path.substringBeforeLast('/', "") }
            .map { (where, songs) ->
                Found(
                    tree = where.first,
                    directory = where.second.split('/').filter { it.isNotBlank() },
                    songs = songs.sortedWith { a, b -> NATURAL.compare(a.second, b.second) }.map { it.third },
                )
            }
        fun plain(f: Found) = f.directory.lastOrNull() ?: rootName(f.tree)
        val shared = found.groupingBy { plain(it).lowercase() }.eachCount()
        return found.map { f ->
            val name = plain(f)
            // "CD1" says nothing by itself, nor does a name two folders have.
            val unclear = DISC_FOLDER.matches(name) || shared.getValue(name.lowercase()) > 1
            val parent = f.directory.getOrNull(f.directory.size - 2) ?: rootName(f.tree).takeIf { f.directory.isNotEmpty() }
            Folder(
                id = treePrefix(f.tree) + digest(f.directory.joinToString("/")),
                name = if (unclear && parent != null) "$parent / $name" else name,
                songIds = f.songs,
            )
        }.sortedWith { a, b -> NATURAL.compare(a.name, b.name) }
    }

    /**
     * A playlist after its folder changed. One nobody has rearranged takes the folder's own
     * order. One that was keeps its order, with whatever is new to the folder at the end.
     */
    fun merge(now: List<String>, folder: List<String>): List<String> {
        val present = now.toHashSet()
        return if (folder.filter { it in present } == now) folder else now + folder.filter { it !in present }
    }

    /**
     * Brings the playlists in line with a scan. [incomplete] are the chosen folders that could
     * not be read whole: nothing missing from them is taken for gone.
     */
    suspend fun update(
        context: Context,
        folders: List<Folder>,
        incomplete: Set<String>,
        playlistDao: PlaylistDao,
    ) {
        val seen = seen(context)
        val existing = playlistDao.getAllPlaylistsWithSongCount().filter { it.id.startsWith(PREFIX) }.associateBy { it.id }

        val current = folders.mapTo(HashSet()) { it.id }
        val spared = incomplete.map { treePrefix(it.trimEnd('/')) }
        fun gone(id: String) = id !in current && spared.none { id.startsWith(it) }
        existing.keys.filter(::gone).forEach { remove(playlistDao, it) }
        seen.edit { seen.all.keys.filter(::gone).forEach { remove(it) } }

        folders.forEachIndexed { index, folder ->
            // Playlists are listed newest first. Dated so that these come after the ones made
            // on the phone, and by name among themselves.
            val listed = (folders.size - index).toLong()
            val stamp = digest(folder.songIds.joinToString("\n"))
            val here = existing[folder.id]
            val last = seen.getString(folder.id, null)
            when {
                here == null && last != null -> return@forEachIndexed // deleted on the phone
                here == null -> {
                    playlistDao.upsertPlaylist(PlaylistEntity(folder.id, folder.name, createdAt = listed))
                    write(playlistDao, folder.id, folder.songIds)
                }
                else -> {
                    if (here.createdAt != listed) playlistDao.updateCreatedAt(folder.id, listed)
                    if (last == stamp) return@forEachIndexed
                    val now = playlistDao.getSongsForPlaylist(folder.id).map { it.id }
                    write(playlistDao, folder.id, merge(now, folder.songIds))
                }
            }
            seen.edit { putString(folder.id, stamp) }
        }
    }

    /** Takes every folder's playlist away, and forgets which were deleted by hand. */
    suspend fun clear(context: Context, playlistDao: PlaylistDao) {
        playlistDao.getAllPlaylistsWithSongCount().map { it.id }.filter { it.startsWith(PREFIX) }
            .forEach { remove(playlistDao, it) }
        seen(context).edit { clear() }
    }

    private suspend fun write(playlistDao: PlaylistDao, id: String, songIds: List<String>) {
        playlistDao.deleteTracksForPlaylist(id)
        playlistDao.upsertTracks(songIds.mapIndexed { i, song -> PlaylistTrackEntity(playlistId = id, songId = song, position = i) })
    }

    private suspend fun remove(playlistDao: PlaylistDao, id: String) {
        playlistDao.deleteTracksForPlaylist(id)
        playlistDao.deletePlaylistById(id)
    }

    /** The songs each folder held when its playlist was last written, as a digest by playlist id. */
    private fun seen(context: Context) = context.getSharedPreferences("folder_playlists", Context.MODE_PRIVATE)

    private fun treePrefix(tree: String) = "$PREFIX${digest(tree)}:"

    /** An address or a path cut down to letters and digits, which a screen's route can carry. */
    private fun digest(of: String): String =
        MessageDigest.getInstance("SHA-1").digest(of.toByteArray()).take(10).joinToString("") { "%02x".format(it) }

    /** By name without regard to case, and by number where there is one: "2" before "10". */
    internal val NATURAL = Comparator<String> { a, b ->
        val left = PARTS.findAll(a.lowercase()).map { it.value }.toList()
        val right = PARTS.findAll(b.lowercase()).map { it.value }.toList()
        for (i in 0 until minOf(left.size, right.size)) {
            val x = left[i]
            val y = right[i]
            val order = if (x[0] in '0'..'9' && y[0] in '0'..'9') {
                x.toBigInteger().compareTo(y.toBigInteger())
            } else {
                x.compareTo(y)
            }
            if (order != 0) return@Comparator order
        }
        if (left.size != right.size) left.size - right.size else a.compareTo(b)
    }

    private val PARTS = Regex("[0-9]+|[^0-9]+")
}
