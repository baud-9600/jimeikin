package com.wanderwildwood.jimeikin

import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** A way to find a song's address: its name, and what to ask. */
typealias AddressWay = Pair<String, suspend (String) -> String>

/**
 * The ways a song's address is found, and which goes first for a song.
 *
 * YouTube sometimes gives an address and then refuses to play from it. The way that gave it goes
 * last for that song for a while, so asking again is not answered with the same refusal. And it
 * sometimes takes a phone for a machine, for a moment: then every way is asked once more.
 */
class AddressWays(
    private val keepMs: Long = 30L * 60L * 1000L,
    private val tries: Int = 3,
    private val pauseMs: Long = 2_000L,
) {
    private class Refused(val since: Long, val by: MutableList<String> = mutableListOf())

    private val gave = HashMap<String, String>()
    private val refused = HashMap<String, Refused>()

    /** The first address one of [ways] finds, with the name of that way. */
    suspend fun find(id: String, now: Long, vararg ways: AddressWay): Pair<String, String> {
        val order = inOrder(id, now, ways)
        var last: Exception? = null
        for (round in 1..2) {
            for (way in order) {
                try {
                    val url = way.second(id)
                    synchronized(this) { gave[id] = way.first }
                    return url to way.first
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Of all that went wrong, the one that may pass is the one to go by.
                    if (last == null || !mayPass(last) || mayPass(e)) last = e
                }
            }
            if (round == 2 || !mayPass(last)) break
            delay(pauseMs)
        }
        throw last ?: IllegalStateException("No way to look for $id")
    }

    /** The address found for [id] was refused; true when it is worth looking for another at once. */
    @Synchronized
    fun refused(id: String, now: Long): Boolean {
        forgetOld(now)
        val r = refused.getOrPut(id) { Refused(now) }
        r.by += gave[id].orEmpty()
        return r.by.size < tries
    }

    @Synchronized
    private fun inOrder(id: String, now: Long, ways: Array<out AddressWay>): List<AddressWay> {
        forgetOld(now)
        val by = refused[id]?.by.orEmpty()
        return ways.sortedBy { way -> by.count { it == way.first } }
    }

    private fun forgetOld(now: Long) {
        refused.values.removeAll { now - it.since >= keepMs }
        if (gave.size > 500) gave.clear()
    }

    companion object {
        /** YouTube asking whether this is a machine, or saying it was asked too often. */
        internal fun mayPass(e: Throwable?): Boolean {
            val all = generateSequence(e) { it.cause }.take(8).toList()
            if (all.any { it is UnknownHostException }) return false
            return all.any { it.javaClass.simpleName in setOf("ReCaptchaException", "SignInConfirmNotBotException") || it.message.orEmpty().let { m -> "not a bot" in m || "429" in m } }
        }
    }
}
