package com.wanderwildwood.jimeikin

import com.wanderwildwood.jimeikin.data.RadioStationEntity
import com.wanderwildwood.jimeikin.ui.tellApart
import org.junit.Assert.assertEquals
import org.junit.Test

class TellApartTest {
    private fun station(id: String, title: String, place: String, url: String = "https://$id.example.org/live") =
        RadioStationEntity(id = id, title = title, place = place, country = "", streamUrl = url, keptAtMillis = 0L)

    @Test
    fun namesOfTheirOwnNeedNothingMore() {
        assertEquals(emptyMap<String, String>(), tellApart(listOf(station("a", "Night Owl Jazz", "x"), station("b", "Lantern Classical", "x"))))
    }

    @Test
    fun namesakesShowWhereTheyAre() {
        val stations = listOf(station("a", "City Radio", "Northton"), station("b", "city radio ", "Southby"), station("c", "Other", "Northton"))
        assertEquals(mapOf("a" to "Northton", "b" to "Southby"), tellApart(stations))
    }

    @Test
    fun namesakesInOnePlaceOrNoneShowTheStream() {
        val stations = listOf(station("a", "City Radio", "Northton"), station("b", "City Radio", "Northton"), station("c", "City Radio", ""))
        assertEquals(
            mapOf("a" to "a.example.org/live", "b" to "b.example.org/live", "c" to "c.example.org/live"),
            tellApart(stations),
        )
    }
}
