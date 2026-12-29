package com.wanderwildwood.jimeikin

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressWaysTest {
    private val ways = AddressWays(keepMs = 1000)
    private var firstFails = false
    private var secondFails = false

    private fun find(id: String, now: Long) = runBlocking {
        ways.find(
            id, now,
            "one" to { if (firstFails) error("no") else "one/$it" },
            "two" to { if (secondFails) error("no") else "two/$it" },
        )
    }

    @Test
    fun `the first way is asked first, and the second when it fails`() {
        assertEquals("one/a" to "one", find("a", 0))
        firstFails = true
        assertEquals("two/a" to "two", find("a", 0))
    }

    @Test
    fun `a refused address is looked for the second way, for that song only`() {
        find("a", 0)
        assertTrue(ways.refused("a", 0))
        assertEquals("two/a" to "two", find("a", 10))
        assertEquals("one/b" to "one", find("b", 10))
    }

    @Test
    fun `the first way is still there when the second fails`() {
        find("a", 0)
        ways.refused("a", 0)
        secondFails = true
        assertEquals("one/a" to "one", find("a", 10))
    }

    @Test
    fun `it is the way that gave the address that goes last, not always the first`() {
        firstFails = true
        assertEquals("two", find("a", 0).second)
        assertTrue(ways.refused("a", 0))
        firstFails = false
        assertEquals("one", find("a", 10).second)
        assertTrue(ways.refused("a", 10))
        assertEquals("each refused once: the usual order", "one", find("a", 20).second)
    }

    @Test
    fun `a third refusal is the end of it, until a while has passed`() {
        find("a", 0)
        assertTrue(ways.refused("a", 0))
        assertTrue(ways.refused("a", 100))
        assertFalse(ways.refused("a", 500))
        assertEquals("one/a" to "one", find("a", 1000))
        assertTrue(ways.refused("a", 1000))
    }

    @Test
    fun `taken for a machine, nothing is asked twice and the reader can be told`() {
        var asked = 0
        val one: AddressWay = "one" to { asked++; error("status LOGIN_REQUIRED: Sign in to confirm you're not a bot") }
        val two: AddressWay = "two" to { asked++; error("nothing") }
        val e = runCatching { runBlocking { ways.find("a", 0, one, two) } }.exceptionOrNull()
        assertTrue(e is com.wanderwildwood.jimeikin.playback.TakenForMachine)
        assertEquals(2, asked)
    }

    @Test
    fun `taken for a machine one way, the other may still have it`() = runBlocking {
        val one: AddressWay = "one" to { error("Sign in to confirm you're not a bot") }
        val two: AddressWay = "two" to { "two/$it" }
        assertEquals("two/a" to "two", ways.find("a", 0, one, two))
    }

    @Test
    fun `no connection is not a doubt`() {
        val offline: AddressWay = "one" to { throw IllegalStateException("not a bot", java.net.UnknownHostException("x")) }
        val e = runCatching { runBlocking { ways.find("a", 0, offline) } }.exceptionOrNull()
        assertFalse(e is com.wanderwildwood.jimeikin.playback.TakenForMachine)
        assertTrue(e is IllegalStateException)
    }
}
