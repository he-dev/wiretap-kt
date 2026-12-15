package wiretap.slf4j

import kotlin.test.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.slf4j.event.Level
import wiretap.core.*
import wiretap.data.*

class PropertyLoggerTest {
    private val native = RecordingLogger()
    private val logger = native.wired
    private val events = native.events

    @Test
    fun cachedDecoratorKeepsArgumentsAndExceptions() {
        val cause = Exception("failed")
        beginActivity("import").use {
            logger.first.wire(wire("rows" to 1)).wire("rows" to 3, "file" to "customers.csv").info("Read {} rows.", 3)
            logger.info("Failed.", cause)
        }
        logger.info("Outside.")
        assertEquals("Read {} rows.", events[0].message)
        assertEquals(3, events[0].arguments.single())
        assertEquals("import", events[0].keyValuePairs.single { it.key == "activity.about" }.value)
        assertEquals("first", events[0].keyValuePairs.single { it.key == "activity.event" }.value)
        assertEquals(3, events[0].keyValuePairs.single { it.key == "rows" }.value)
        assertTrue(events[1].keyValuePairs.none { it.key == "activity.event" || it.key == "rows" })
        assertEquals("customers.csv", events[0].keyValuePairs.single { it.key == "file" }.value)
        assertSame(cause, events[1].throwable)
        assertTrue(events[2].keyValuePairs.isNullOrEmpty())
    }

    @Test
    fun forwardsStructuredEvent() = runBlocking {
        val cause = Exception("failed")
        withActivity("work", wire("rows" to 3)) {
            logger.debug("{}", wire("disabled") { error("disabled") })
            logger.wire(Last, Fail).warn("end", cause)
        }
        val event = events.single()
        assertEquals(Level.WARN, event.level)
        assertSame(cause, event.throwable)
        assertEquals("end", event.message)
        val fields = event.fields
        assertEquals("work", fields["activity.about"])
        assertEquals("last", fields["activity.event"])
        assertEquals(3, fields["rows"])
    }

    @Test
    fun nestedActivitiesAcrossSuspension() = runBlocking {
        withActivity("empty") { yield() }
        assertTrue(events.isEmpty())
        val cause = Exception("failed")
        val result = withActivity("work", Baseline, wire("file" to "customers.csv")) {
            logger.debug("{}", wire("disabled") { error("disabled") })
            logger.first.info("start")
            withActivity("nested", Internal) {
                yield()
                logger.wire(Tick).info("middle")
            }
            logger.wire(Last, Fail).info("end", cause)
            42
        }
        assertEquals(42, result)
        assertNull(ActivityScope.current())
        assertEquals(listOf("start", "middle", "end"), events.map { it.message })
        val fields = events.map { it.fields }
        assertEquals(listOf("first", "tick", "last"), fields.map { it["activity.event"] })
        assertEquals(listOf("baseline", "internal", "baseline"), fields.map { it["activity.story"] })
        assertTrue(fields.all { it["file"] == "customers.csv" })
        assertEquals(fields.first()["trace.span_id"], fields[1]["trace.parent_id"])
        assertTrue("activity.elapsed_ms" in fields[1])
        assertTrue("activity.duration_ms" in fields.last())
        assertSame(cause, events.last().throwable)
    }

    @Test
    fun ordinaryThrowableAndWrappedThrowable() {
        val cause = Exception("failed")
        logger.info("Read {}", wire("file" to "a"), cause)
        assertSame(cause, events.single().throwable)
        logger.info("Value {}", wire("value" to cause))
        assertNull(events.last().throwable)
        assertEquals(cause.toString(), events.last().arguments.single())
    }

    @Test
    fun fluentBuilderUsesTheSameBinding() {
        logger.atInfo().addKeyValue("rows", 3).addArgument(wire("rows")).log("Read {}")
        assertEquals("3", events.single().arguments.single())
        assertEquals(3, events.single().keyValuePairs.single().value)
    }
}
