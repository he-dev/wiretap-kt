package wiretap

import kotlin.test.*
import wiretap.core.ActivityScope
import wiretap.core.beginActivity
import wiretap.core.evaluate
import wiretap.core.wire
import wiretap.data.*

class ActivityScopeTest {
    @Test
    fun scopeAcceptsComposedProperties() {
        val scope = ActivityScope("work", Last + Okay)
        assertEquals("last", LogEventContext().evaluate(scope.properties.single { it.name == LastEvent.name }) { fail(it) })
        assertTrue(scope.properties.any { it.name == "activity.duration_ms" })
        assertEquals("okay", LogEventContext().evaluate(scope.properties.single { it.name == Okay.name }) { fail(it) })
    }

    @Test
    fun manualScopeStaysCurrentThroughCatchAndClosesOnce() {
        val activity = beginActivity("manual")
        try {
            assertSame(activity, ActivityScope.current())
            error("failed")
        } catch (failure: IllegalStateException) {
            assertEquals("failed", failure.message)
            assertSame(activity, ActivityScope.current())
        } finally {
            activity.close()
        }
        assertNull(ActivityScope.current())
        val result = beginActivity("next").use { next ->
            activity.close()
            assertSame(next, ActivityScope.current())
            42
        }
        assertEquals(42, result)
        assertNull(ActivityScope.current())
    }

    @Test
    fun nestedScopes() {
        assertNull(ActivityScope.current())
        beginActivity("outer", Baseline, wire("id" to 1)).use { outer ->
            assertFailsWith<IllegalStateException> {
                beginActivity("inner", Internal).use { inner ->
                    assertSame(inner, ActivityScope.current())
                    assertEquals(outer.trace.id, inner.trace.id)
                    assertEquals(outer.trace.spanId, inner.trace.parentId)
                    assertNotEquals(outer.trace.spanId, inner.trace.spanId)
                    assertEquals(1, inner.depth)
                    assertEquals(1, LogEventContext().evaluate(inner.properties.first { it.name == "id" }) { fail(it) })
                    assertEquals("internal", LogEventContext().evaluate(inner.properties.first { it.name == "activity.story" }) { fail(it) })
                    assertEquals("inner", LogEventContext().evaluate(inner.properties.first { it.name == "activity.about" }) { fail(it) })
                    assertEquals(inner.trace.spanId, LogEventContext().evaluate(inner.properties.first { it.name == "trace.span_id" }) { fail(it) })
                    assertEquals(outer.trace.spanId, LogEventContext().evaluate(inner.properties.first { it.name == "trace.parent_id" }) { fail(it) })
                    assertTrue(inner.properties.none { it.name == "activity.elapsed_ms" })
                    assertTrue(inner.properties.none { it.name == "activity.duration_ms" })
                    error("exit")
                }
            }
            assertSame(outer, ActivityScope.current())
            assertEquals("baseline", LogEventContext().evaluate(outer.properties.first { it.name == "activity.story" }) { fail(it) })
        }
        assertNull(ActivityScope.current())
    }

    @Test
    fun continuation() {
        val id = "a".repeat(32)
        val span = "b".repeat(16)
        beginActivity("outer").use {
            assertNull(ActivityScope("incoming", traceId = id).trace.parentId)
            val trace = ActivityScope("incoming", traceId = id, parentId = span).trace
            assertEquals(id, trace.id)
            assertEquals(span, trace.parentId)
        }
        assertFailsWith<IllegalArgumentException> { TraceW3C.create("0".repeat(32)) }
        assertFailsWith<IllegalArgumentException> { TraceW3C.create(id, "oops") }
    }
}
