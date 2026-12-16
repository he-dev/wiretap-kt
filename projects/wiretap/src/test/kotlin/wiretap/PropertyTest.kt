package wiretap

import kotlin.test.*
import wiretap.core.beginActivity
import wiretap.core.wire
import wiretap.data.*

class PropertyTest {
    @Test
    fun allowsNestedStateOverridesWithoutChangingTheParent() {
        val defaults = Baseline + wire("rows" to 1)
        val overrides = Internal + wire("rows" to 2)
        beginActivity("outer", defaults).use { outer ->
            beginActivity("inner", overrides).use { inner ->
                assertEquals("inner", inner.properties.single { it.name == Activity.About.name }.getValue(LogEventContext()))
                assertEquals(1, inner.properties.count { it.name == Trace.SpanId.name })
                assertTrue(inner.state.all { it.name == "rows" || it.name == Activity.Story.name })
                assertEquals(2, inner.state.first { it.name == "rows" }.getValue(LogEventContext()))
                assertEquals("internal", inner.state.first { it.name == "activity.story" }.getValue(LogEventContext()))
            }
            assertEquals(1, outer.state.first { it.name == "rows" }.getValue(LogEventContext()))
            assertEquals("baseline", outer.state.first { it.name == "activity.story" }.getValue(LogEventContext()))
        }
    }
}
