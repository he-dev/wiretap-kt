package wiretap

import kotlin.test.*
import wiretap.core.beginActivity
import wiretap.core.wire
import wiretap.data.*

class PropertyTest {
    @Test
    fun compositionAndPrecedence() {
        val defaults = Baseline + wire("rows" to 1)
        val overrides = Internal + wire("rows" to 2)
        beginActivity("outer", defaults).use { outer ->
            beginActivity("inner", overrides).use { inner ->
                assertEquals(2, inner.properties.first { it.name == "rows" }.getValue(LogEventContext()))
                assertEquals("internal", inner.properties.first { it.name == "activity.story" }.getValue(LogEventContext()))
            }
            assertEquals(1, outer.properties.first { it.name == "rows" }.getValue(LogEventContext()))
            assertEquals("baseline", outer.properties.first { it.name == "activity.story" }.getValue(LogEventContext()))
        }
    }
}
