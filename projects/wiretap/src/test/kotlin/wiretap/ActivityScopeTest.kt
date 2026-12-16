package wiretap

import kotlin.test.*
import wiretap.core.beginActivity
import wiretap.data.ActivityScope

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
}
