package wiretap.data

import kotlin.test.*
import wiretap.core.beginActivity
import wiretap.core.wire

class ActivityScopeTest {
    @Test
    fun restoresTheParentScopeAfterAnException() {
        assertNull(ActivityScope.current())
        beginActivity("outer").use { outer ->
            val inner = beginActivity("inner")
            assertFailsWith<IllegalStateException> {
                inner.use {
                    assertSame(inner, ActivityScope.current())
                    assertEquals(outer.trace.id, inner.trace.id)
                    assertEquals(outer.trace.spanId, inner.trace.parentId)
                    assertNotEquals(outer.trace.spanId, inner.trace.spanId)
                    error("exit")
                }
            }
            assertSame(outer, ActivityScope.current())
            inner.close()
            assertSame(outer, ActivityScope.current())
        }
        assertNull(ActivityScope.current())
    }

    @Test
    fun continuesIncomingTracesAndRejectsInvalidIds() {
        val id = "a".repeat(32)
        val span = "b".repeat(16)
        beginActivity("outer").use {
            beginActivity("incoming", traceId = id).use { assertNull(it.trace.parentId) }
            beginActivity("incoming", traceId = id, parentId = span).use {
                assertEquals(id, it.trace.id)
                assertEquals(span, it.trace.parentId)
            }
        }
        assertFailsWith<IllegalArgumentException> { beginActivity("bad", traceId = "0".repeat(32)).close() }
        assertFailsWith<IllegalArgumentException> { beginActivity("bad", traceId = id, parentId = "oops").close() }
    }

    @Test
    fun inheritsStateWhenAChildDeclaresNoProperties() {
        beginActivity("root").use { root ->
            assertNull(root.state)
            beginActivity("parent", wire("rows" to 1)).use { parent ->
                beginActivity("child").use { child ->
                    assertSame(assertNotNull(parent.state), child.state)
                }
            }
        }
    }

    @Test
    fun allowsNestedStateOverridesWithoutChangingTheParent() {
        val defaults = Baseline + wire("rows" to 1)
        val overrides = Internal + wire("rows" to 2)
        beginActivity("outer", defaults).use { outer ->
            beginActivity("inner", overrides).use { inner ->
                assertEquals("inner", inner.properties.single { it.name == Activity.About.name }.getValue(LogEventContext()))
                assertEquals(1, inner.properties.count { it.name == Trace.SpanId.name })
                val innerState = assertNotNull(inner.state)
                assertTrue(innerState.all { it.name == "rows" || it.name == Activity.Story.name })
                assertEquals(2, innerState.first { it.name == "rows" }.getValue(LogEventContext()))
                assertEquals("internal", innerState.first { it.name == "activity.story" }.getValue(LogEventContext()))
            }
            val outerState = assertNotNull(outer.state)
            assertEquals(1, outerState.first { it.name == "rows" }.getValue(LogEventContext()))
            assertEquals("baseline", outerState.first { it.name == "activity.story" }.getValue(LogEventContext()))
        }
    }
}
