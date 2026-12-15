package wiretap.slf4j

import kotlin.test.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import wiretap.core.*
import wiretap.data.*

class ActivityLoggingTest {
    private val native = RecordingLogger()
    private val logger = native.wired
    private val events = native.events

    @Test
    fun rootCreatedInsideAnActivityFollowsTheCurrentScope() = runBlocking {
        val root = withActivity("outer", wire("file" to "a")) {
            val root = native.wired
            withActivity("inner") {
                withContext(Dispatchers.Default) {
                    root.first.okay.atInfo().addKeyValue("file", "b").addArgument(wire("file")).log("{}")
                }
            }
            root.info("{}", wire("file"))
            root
        }
        root.info("Outside")
        assertEquals(listOf("inner", "outer", null), events.map { it.fields["activity.about"] })
        assertEquals("b", events.first().arguments.single())
        assertEquals("first", events.first().fields["activity.event"])
        assertEquals("okay", events.first().fields["activity.toast"])
        assertEquals("a", events[1].arguments.single())
        assertFalse("activity.event" in events[1].fields)
        assertTrue(events.last().fields.isEmpty())
    }

    @Test
    fun cachedEnrichmentsFollowTheCallingCoroutine() = runBlocking {
        val cached = logger.first
        val enriched = withActivity("outer", wire("file" to "a")) {
            cached.info("{}", wire("file"))
            val enriched = cached.okay
            withActivity("inner", wire("file" to "b")) {
                withContext(Dispatchers.Default) {
                    enriched.atInfo().addArgument(wire("file")).log("{}")
                }
            }
            enriched.info("{}", wire("file"))
            enriched
        }
        enriched.info("{}", wire("file"))
        assertEquals(listOf("outer", "inner", "outer", null), events.map { it.fields["activity.about"] })
        assertEquals(listOf("a", "b", "a", "{file?}"), events.map { it.arguments.single() })
        assertTrue(events.all { it.fields["activity.event"] == "first" })
        assertEquals("okay", events.last().fields["activity.toast"])
        assertNull(events.last().fields.getValue("file"))
    }

    @Test
    fun wiredAlwaysPublishesTheCurrentActivity() = runBlocking {
        withActivity("import", Baseline, wire("file" to "customers.csv")) { activity ->
            withContext(Dispatchers.Default) {
                logger.info("Ordinary {}", 3)
                logger.info("Imported {} rows in {} ms.", wire("rows" to 42), Activity.DurationMs)
                logger.info("Trace {} for {}", Trace.Id, wire("file"))
            }
            for (event in events) {
                assertEquals("import", event.fields["activity.about"])
                assertEquals("customers.csv", event.fields["file"])
                assertEquals(activity.trace.id, event.fields["trace.id"])
                assertEquals(activity.trace.spanId, event.fields["trace.span_id"])
            }
            assertTrue("activity.elapsed_ms" in events.first().fields)
            assertTrue("activity.elapsed_ms" in events.last().fields)
            val event = events[1]
            assertEquals("Imported {} rows in {} ms.", event.message)
            assertFalse("activity.elapsed_ms" in event.fields)
            assertEquals(42, event.fields["rows"])
            val duration = assertIs<Long>(event.fields["activity.duration_ms"])
            assertEquals(duration.toString(), event.arguments[1])
            assertEquals(listOf(activity.trace.id, "customers.csv"), events[2].arguments)
        }
    }

    @Test
    fun plainAndFluentStatementsFollowTheScope() {
        beginActivity("outer", wire("batch" to 5)).use {
            logger.info("Before")
            beginActivity("inner").use {
                logger.atInfo().log("Inside")
            }
            logger.info("After")
        }
        logger.info("Outside")
        assertEquals(listOf("outer", "inner", "outer", null), events.map { it.fields["activity.about"] })
        assertEquals(5, events[1].fields["batch"])
        assertTrue(events.last().fields.isEmpty())
    }
}
