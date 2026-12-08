package app.bazilo.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GameIdTest {
    @Test
    fun acceptsLowercaseKebabCase() {
        assertEquals("time-bomb", GameId("time-bomb").value)
        assertEquals("outsider", GameId("outsider").toString())
    }

    @Test
    fun rejectsInvalidIds() {
        listOf("", " ", "Outsider", "time bomb", "-bomb", "bomb-", "time--bomb", "mäxchen").forEach {
            assertFailsWith<IllegalArgumentException>(it) { GameId(it) }
        }
    }
}
