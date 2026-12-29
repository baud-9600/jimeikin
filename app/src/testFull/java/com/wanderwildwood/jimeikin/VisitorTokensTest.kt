package com.wanderwildwood.jimeikin

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisitorTokensTest {
    private val tokens = ArrayDeque(listOf("bad", "worse", "good", "spare"))
    private val dropped = mutableListOf<String?>()
    private fun next(bad: String?): String? { dropped += bad; return tokens.removeFirstOrNull() }

    @Test
    fun `a token whose addresses are refused is replaced until one plays`() = runBlocking {
        val url = askWithTokens(token = ::next, ask = { "address/$it" }, plays = { it.endsWith("good") })
        assertEquals("address/good", url)
        assertEquals(listOf(null, "bad", "worse"), dropped)
    }

    @Test
    fun `a good token is asked once`() = runBlocking {
        assertEquals("address/bad", askWithTokens(token = ::next, ask = { "address/$it" }, plays = { true }))
        assertEquals(1, dropped.size)
    }

    @Test
    fun `it stops after three, saying why`() {
        val e = runCatching { runBlocking { askWithTokens(token = ::next, ask = { "address/$it" }, plays = { false }) } }.exceptionOrNull()
        assertEquals("The address was refused", e?.message)
        assertEquals(3, dropped.size)
    }

    @Test
    fun `an asking that fails gets one other token and no more`() {
        val e = runCatching { runBlocking { askWithTokens(token = ::next, ask = { error("not a bot") }, plays = { true }) } }.exceptionOrNull()
        assertEquals("not a bot", e?.message)
        assertEquals(2, dropped.size)
    }

    @Test
    fun `a stale token is replaced too, but not for want of a connection`() {
        runBlocking { askWithTokens(token = ::next, ask = { if (it == "bad") error("LOGIN_REQUIRED") else it }, plays = { true }) }
        assertEquals(2, dropped.size)
        val e = runCatching { runBlocking { askWithTokens(token = ::next, ask = { throw java.net.UnknownHostException("x") }, plays = { true }) } }
        assertTrue(e.exceptionOrNull() is java.net.UnknownHostException)
        assertEquals(3, dropped.size)
    }
}
