package wiretap.slf4j

import kotlin.test.*
import kotlinx.coroutines.runBlocking
import wiretap.core.*
import wiretap.data.Activity
import wiretap.data.withFormat

class ActivityTimingTest {
    private val native = RecordingLogger()
    private val logger = native.wired
    private val events = native.events

    @Test
    fun formattedReferenceAndTimingAreStable() {
        beginActivity("import").use {
            logger.last.okay.info("{} {}", Activity.DurationMs.withFormat("%06d"), Activity.DurationMs)
        }
        val event = events.single()
        val ms = assertIs<Long>(event.fields["activity.duration_ms"])
        assertEquals(ms.toString().padStart(6, '0'), event.arguments[0])
        assertEquals(ms.toString(), event.arguments[1])
        assertEquals("last", event.fields["activity.event"])
        assertEquals("okay", event.fields["activity.toast"])
        assertFalse("activity.elapsed_ms" in event.fields)
    }

    @Test
    fun explicitTimingsSurviveAutomaticTimingSelection() {
        beginActivity("import", wire("activity.elapsed_ms" to null)).use {
            logger.last.info("{} {}", wire("activity.elapsed_ms"), wire("activity.duration_ms" to 19L))
            logger.info("{}", wire("activity.duration_ms" to null))
        }
        assertEquals("{activity.elapsed_ms?}", events.first().arguments.first())
        assertNull(events.first().fields.getValue("activity.elapsed_ms"))
        assertEquals(19L, events.first().fields["activity.duration_ms"])
        assertNull(events.last().fields.getValue("activity.duration_ms"))
        assertNull(events.last().fields.getValue("activity.elapsed_ms"))
    }

    @Test
    fun timingDependsOnPropertiesRatherThanEventLabels() {
        beginActivity("import").use {
            logger.info("{}", wire("activity.event" to "last"))
            logger.last.info("{}", wire("activity.event" to "tick"))
            logger.info("{}", wire("activity.duration_ms" to null))
            logger.info("{} {}", wire("activity.duration_ms" to 123L), wire("activity.duration_ms"))
        }

        assertIs<Long>(events[0].fields["activity.elapsed_ms"])
        assertFalse("activity.duration_ms" in events[0].fields)
        assertEquals("tick", events[1].fields["activity.event"])
        assertIs<Long>(events[1].fields["activity.duration_ms"])
        assertNull(events[2].fields.getValue("activity.duration_ms"))
        assertEquals(listOf("123", "123"), events[3].arguments)
        for (event in events.drop(1)) {
            assertFalse("activity.elapsed_ms" in event.fields)
        }
    }

    @Test
    fun timingSuppliersReadTheClockEvenWhenFieldsAlreadyExist() {
        beginActivity("import").use {
            logger.last.atInfo().addKeyValue("activity.duration_ms", -1L)
                .addKeyValue("activity.elapsed_ms", null as Any?)
                .addArgument(Activity.DurationMs.withFormat("%03d"))
                .addArgument(Activity.ElapsedMs).log("{} {}")
        }
        val event = events.single()
        val ms = assertIs<Long>(event.fields["activity.duration_ms"])
        assertTrue(ms >= 0)
        assertEquals(ms, event.fields["activity.elapsed_ms"])
        assertEquals(ms.toString().padStart(3, '0'), event.arguments.first())
        assertEquals(ms.toString(), event.arguments.last())
    }

    @Test
    fun clockIsSharedWithinAnEventAndFreshForTheNext() = runBlocking {
        withActivity("import") {
            logger.info("{} {} {}", Activity.ElapsedMs, wire("pause") { Thread.sleep(10); 10 }, Activity.DurationMs)
            logger.last.atInfo().log("Done")
        }
        val first = events.first()
        val elapsed = assertIs<Long>(first.fields["activity.elapsed_ms"])
        assertEquals(elapsed.toString(), first.arguments.first())
        assertEquals(elapsed.toString(), first.arguments.last())
        assertEquals(elapsed, first.fields["activity.duration_ms"])
        assertTrue(assertIs<Long>(events.last().fields["activity.duration_ms"]) > elapsed)
        assertFalse("activity.elapsed_ms" in events.last().fields)
    }
}
