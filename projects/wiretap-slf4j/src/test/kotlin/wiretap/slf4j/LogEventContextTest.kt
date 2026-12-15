package wiretap.slf4j

import kotlin.test.*
import kotlinx.coroutines.*
import wiretap.core.beginActivity
import wiretap.core.wire
import wiretap.core.wired
import wiretap.core.withActivity
import wiretap.data.Activity
import wiretap.data.LogEventContext

class LogEventContextTest {
    @Test
    fun pathStaysStructuredAndSuppliersCanReadEarlierFields() = runBlocking {
        val native = RecordingLogger()
        withActivity("import") {
            withActivity("validate") { scope ->
                native.wired.info("{} {} {} {}", Activity.Path, wire("rows" to 3),
                    wire("double") { (this["rows"] as Int) * 2 },
                    wire("debug") { "$depth ${path?.joinToString(" > ")}" })
                val event = native.events.single()
                assertSame(scope.path, event.fields["activity.path"])
                assertEquals(listOf("import", "validate"), event.fields["activity.path"])
                assertEquals(6, event.fields["double"])
                assertEquals("1 import > validate", event.fields["debug"])
            }
        }
    }

    @Test
    fun concurrentEventsKeepSeparateValuesAndShareTheActivityPath() = runBlocking {
        withActivity("work") { scope ->
            val contexts = (1..8).map { index ->
                async(Dispatchers.Default) {
                    val native = RecordingLogger()
                    lateinit var captured: LogEventContext
                    native.wired.info("{} {}", wire("id" to index), wire("sample") {
                        captured = this
                        elapsedMs
                    })
                    val fields = native.events.single().fields
                    assertEquals(index, captured["id"])
                    assertEquals(fields["sample"], fields["activity.elapsed_ms"])
                    captured
                }
            }.awaitAll()
            assertEquals(8, contexts.toSet().size)
            for (context in contexts) {
                assertEquals(scope.depth, context.depth)
                assertSame(scope.path, context.path)
            }
        }
    }

    @Test
    fun suppliersGetDistinctContextsWithTheSameFrozenTime() {
        val native = RecordingLogger()
        lateinit var first: LogEventContext
        lateinit var second: LogEventContext
        beginActivity("work").use {
            native.wired.info("{} {}", wire("one") {
                first = this
                1
            }, wire("two") {
                second = this
                this["one"]
            })
        }
        assertNotSame(first, second)
        assertNotNull(first.elapsedMs)
        assertEquals(first.elapsedMs, second.elapsedMs)
        assertEquals(1, native.events.single().fields["two"])
    }

    @Test
    fun noActivityStillAllowsCustomFields() {
        val native = RecordingLogger()
        native.wired.info("{}", wire("location") { path?.firstOrNull() ?: "outside" })
        assertEquals(mapOf<String, Any?>("location" to "outside"), native.events.single().fields)
    }
}
