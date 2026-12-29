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
        assertTrue(ways.refused("a", 0))
        assertEquals("two/a" to "two", find("a", 10))
        assertEquals("one/b" to "one", find("b", 10))
    }

    @Test
    fun `the first way is still there when the second fails`() {
        ways.refused("a", 0)
        secondFails = true
        assertEquals("one/a" to "one", find("a", 10))
    }

    @Test
    fun `a second refusal is the end of it, until a while has passed`() {
        assertTrue(ways.refused("a", 0))
        assertFalse(ways.refused("a", 500))
        assertEquals("one/a" to "one", find("a", 1000))
        assertTrue(ways.refused("a", 1000))
    }
}
