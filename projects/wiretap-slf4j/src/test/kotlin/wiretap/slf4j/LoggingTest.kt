package wiretap.slf4j

import kotlin.test.*
import org.slf4j.event.Level
import wiretap.core.*
import wiretap.data.Activity
import wiretap.slf4j.core.*

class LoggingTest {
    private val native = RecordingLogger()
    private val logger = native.wired
    private val events = native.events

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
    fun preservesRawValuesWhenFormattingFails() {
        logger.info("{} {} {}", wire("amount" to 123.456, "%.2f"), wire("amount", "%d"), wire("amount", "%.1f"))
        val event = events.single()
        assertEquals(listOf("123.46", "{amount!}", "123.5"), event.arguments)
        assertEquals(123.456, event.fields["amount"])
    }

    @Test
    fun distinguishesMissingValuesFromSupplierFailures() {
        val broken = wire("rows") { error("failed") }
        logger.info("{} {} {} {}", wire("missing"), wire("empty" to null), broken, wire("rows"))
        val event = events.single()
        assertEquals(listOf("{missing?}", "{empty?}", "{rows!}", "{rows!}"), event.arguments)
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
