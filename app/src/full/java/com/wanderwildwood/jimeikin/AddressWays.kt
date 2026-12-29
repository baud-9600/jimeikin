package com.wanderwildwood.jimeikin

/**
 * The two ways a song's address is found, and which goes first for a song.
 *
 * YouTube sometimes gives an address and then refuses to play from it. The way that gave it goes
 * second for that song for a while, so asking again is not answered with the same refusal.
 */
class AddressWays(private val keepMs: Long = 30L * 60L * 1000L) {
    private val refusedFirst = HashMap<String, Long>()

    /** The [first] way's address, or the [second]'s when that fails, with the name of the one that found it. */
    suspend fun find(
        id: String,
        now: Long,
        first: Pair<String, suspend (String) -> String>,
        second: Pair<String, suspend (String) -> String>,
    ): Pair<String, String> {
        val (one, other) = if (isRefused(id, now)) second to first else first to second
        return try {
            one.second(id) to one.first
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            other.second(id) to other.first
        }
    }

    /** The address found for [id] was refused; true when there is another way still to try. */
    @Synchronized
    fun refused(id: String, now: Long): Boolean {
        if (isRefused(id, now)) return false
        refusedFirst[id] = now
        return true
    }

    @Synchronized
    private fun isRefused(id: String, now: Long): Boolean {
        refusedFirst.values.removeAll { now - it >= keepMs }
        return id in refusedFirst
    }
}
