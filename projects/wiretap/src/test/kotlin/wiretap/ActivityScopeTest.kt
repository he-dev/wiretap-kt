package wiretap

import kotlin.test.*
import wiretap.data.ActivityScope
import wiretap.core.beginActivity
import wiretap.core.wire
import wiretap.data.*

class ActivityScopeTest {
    @Test
    fun scopeAcceptsComposedProperties() {
        val scope = ActivityScope("work", Last + Okay)
        assertEquals("last", scope.properties.single { it.name == LastEvent.name }.getValue(LogEventContext()))
        assertTrue(scope.properties.any { it.name == "activity.duration_ms" })
        assertEquals("okay", scope.properties.single { it.name == Okay.name }.getValue(LogEventContext()))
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
                    assertEquals(1, inner.properties.first { it.name == "id" }.getValue(LogEventContext()))
                    assertEquals("internal", inner.properties.first { it.name == "activity.story" }.getValue(LogEventContext()))
                    assertEquals("inner", inner.properties.first { it.name == "activity.about" }.getValue(LogEventContext()))
                    assertEquals(inner.trace.spanId, inner.properties.first { it.name == "trace.span_id" }.getValue(LogEventContext()))
                    assertEquals(outer.trace.spanId, inner.properties.first { it.name == "trace.parent_id" }.getValue(LogEventContext()))
                    assertTrue(inner.properties.none { it.name == "activity.elapsed_ms" })
                    assertTrue(inner.properties.none { it.name == "activity.duration_ms" })
                    error("exit")
                }
            }
            assertSame(outer, ActivityScope.current())
            assertEquals("baseline", outer.properties.first { it.name == "activity.story" }.getValue(LogEventContext()))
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
