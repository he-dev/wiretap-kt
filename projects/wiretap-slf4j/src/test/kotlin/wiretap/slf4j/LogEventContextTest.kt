package wiretap.slf4j

import kotlin.test.*
import kotlinx.coroutines.*
import wiretap.core.wire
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
                    wire("double") { (properties["rows"] as Int) * 2 },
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
    fun concurrentEventsShareOnlyTheActivity() = runBlocking {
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
                    assertEquals(index, captured.properties["id"])
                    assertEquals(fields["sample"], fields["activity.elapsed_ms"])
                    captured
                }
            }.awaitAll()
            assertEquals(8, contexts.toSet().size)
            for (context in contexts) {
                assertSame(scope, context.activity)
                assertSame(scope.path, context.path)
            }
        }
    }

    @Test
    fun noActivityStillAllowsCustomFields() {
        val native = RecordingLogger()
        native.wired.info("{}", wire("location") { path?.firstOrNull() ?: "outside" })
        assertEquals(mapOf<String, Any?>("location" to "outside"), native.events.single().fields)
    }
}
