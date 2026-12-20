package wiretap.slf4j.util

import kotlin.test.*
import org.slf4j.event.Level
import wiretap.core.*
import wiretap.data.Activity
import wiretap.slf4j.RecordingLogger
import wiretap.slf4j.fields
import wiretap.slf4j.core.*

class WiredLoggerTest {
    private val native = RecordingLogger()
    private val logger = native.wired
    private val events = native.events

    @Test
    fun rejectsNestedWiredLoggers() {
        assertFailsWith<IllegalArgumentException> { WiredLogger(logger) }
    }

    @Test
    fun addsPropertiesToAWiredLoggerWithoutChangingTheOriginal() {
        val extended = logger + wire("batch" to 1) + wire("rows" to 2)
        extended.info("Extended")
        logger.info("Original")
        assertEquals(mapOf("batch" to 1, "rows" to 2), events.first().fields)
        assertTrue(events.last().fields.isEmpty())
    }

    @Test
    fun preservesPropertyPrecedenceAcrossRepeatedWireCalls() {
        val base = native.wired.wire("batch" to 1, "rows" to 2)
        val overrides = wire("rows" to 3) + wire("rows" to 4)
        val extended = base.wire(overrides, wire("step" to "import"))
        assertSame(extended, extended.wired)
        extended.info("Extended")
        base.info("Base")
        assertEquals(mapOf("batch" to 1, "rows" to 4, "step" to "import"), events.first().fields)
        assertEquals(mapOf("batch" to 1, "rows" to 2), events.last().fields)
    }

    @Test
    fun resolvesPropertiesInPriorityOrder() {
        beginActivity("import", wire("rows" to 1)).use {
            val cached = logger.wire("rows" to 2)
            cached.atInfo().addKeyValue("rows", 3).addKeyValue("rows", 4)
                .addArgument(wire("rows")).addArgument(wire("rows" to 5)).addArgument(wire("rows"))
                .log("{} {} {}")
            cached.info("{}", wire("rows"))
            logger.info("{}", wire("rows"))
        }
        assertEquals(listOf("4", "5", "5"), events.first().arguments)
        assertEquals(listOf(5, 2, 1), events.map { event -> event.keyValuePairs.single { it.key == "rows" }.value })
    }

    @Test
    fun doesNotEvaluatePropertiesOfDisabledLogLevels() {
        var calls = 0
        val cached = logger.wire(wire("batch") { ++calls })
        cached.debug("Disabled")
        cached.wire("batch" to null).info("{}", wire("batch"))
        assertEquals(0, calls)
        assertNull(events.single().fields.getValue("batch"))
        cached.info("{} {}", wire("batch"), wire("batch"))
        cached.info("Next")
        assertEquals(listOf("1", "1"), events[1].arguments)
        assertEquals(2, events.last().fields["batch"])
        assertEquals(2, calls)
    }

    @Test
    fun distinguishesRepeatedMissingReferencesFromExplicitNulls() {
        logger.info("{} {} {} {}", wire("missing"), wire("missing"), wire("empty" to null), wire("empty"))
        val event = events.single()
        assertEquals(listOf("{missing?}", "{missing?}", "null", "null"), event.arguments)
        assertNull(event.fields.getValue("missing"))
        assertNull(event.fields.getValue("empty"))
    }

    @Test
    fun distinguishesMissingValuesFromSupplierFailures() {
        val broken = wire("rows") { error("failed") }
        logger.info("{} {} {} {}", wire("missing"), wire("empty" to null), broken, wire("rows"))
        val event = events.single()
        assertEquals(listOf("{missing?}", "null", "{rows!IllegalStateException}", "null"), event.arguments)
        for (key in listOf("missing", "empty", "rows")) {
            assertNull(event.fields.getValue(key))
        }
    }

    @Test
    fun exposesActivityPathDepthAndEarlierFieldsToSuppliers() {
        beginActivity("import").use {
            beginActivity("validate").use {
                logger.info("{} {} {}", Activity.Path, wire("rows" to 3), wire("double") { (this["rows"] as Int) * 2 })
            }
        }
        val fields = events.single().fields
        assertEquals(listOf("import", "validate"), fields["activity.path"])
        assertEquals(1, fields["activity.depth"])
        assertEquals(6, fields["double"])
    }

    @Test
    fun forwardsTrailingExceptionsAndKeepsWrappedExceptionsAsData() {
        val cause = Exception("failed")
        logger.fail.warn("Import failed", cause)
        logger.info("Value {}", wire("failure" to cause))
        assertEquals(Level.WARN, events.first().level)
        assertSame(cause, events.first().throwable)
        assertNull(events.last().throwable)
        assertSame(cause, events.last().fields["failure"])
        assertEquals(cause.toString(), events.last().arguments.single())
    }
}
