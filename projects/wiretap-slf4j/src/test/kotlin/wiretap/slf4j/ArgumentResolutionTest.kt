package wiretap.slf4j

import kotlin.test.*
import kotlinx.coroutines.runBlocking
import wiretap.core.*
import wiretap.data.*

class ArgumentResolutionTest {
    private val native = RecordingLogger()
    private val logger = native.wired
    private val events = native.events

    @Test
    fun nullValuesUseTheSamePlaceholderAsMissingReferences() {
        logger.info("Missing {}", wire("customer.name", format = "%.2f"))
        logger.wire("customer.name" to null).info("Null {}", wire("customer.name"))
        logger.info("Explicit {}", wire("customer.name" to null))
        logger.wire("customer.name" to "Alice").info("Lazy {}", wire("customer.name") { null })
        assertEquals(4, events.size)
        for (event in events) {
            assertEquals("{customer.name?}", event.arguments.single())
            assertNull(event.fields.getValue("customer.name"))
        }
    }

    @Test
    fun argumentsResolveLeftToRight() {
        beginActivity("work", wire("rows" to 1)).use {
            logger.wire("rows" to 2).info("{} {} {} {}", wire("rows" to 3), wire("rows"), wire("rows" to 4), "end")
        }
        val event = events.single()
        assertEquals(listOf("3", "3", "4", "end"), event.arguments)
        assertEquals(4, event.keyValuePairs.single { it.key == "rows" }.value)
        logger.info("{} {}", wire("file" to "a"), wire("file"))
        assertEquals("a", events.last().arguments.last())
        assertEquals("a", events.last().fields["file"])
        logger.wire("rows" to 1).info("{} {}", wire("rows" to 2), wire("rows"))
        assertEquals(listOf("2", "2"), events.last().arguments)
        assertEquals(2, events.last().fields["rows"])
    }

    @Test
    fun fluentValuesAndArgumentsOverrideLoggerAndScope() {
        beginActivity("work", wire("rows" to 1)).use {
            logger.wire("rows" to 2).atInfo()
                .addKeyValue("rows", 3)
                .addKeyValue("rows", 4)
                .addArgument(wire("rows"))
                .addArgument(wire("rows" to 5, format = "%03d"))
                .addArgument(wire("rows"))
                .addArgument(wire("rows" to null))
                .addArgument(wire("rows"))
                .log("{} {} {} {} {}")
        }
        val event = events.single()
        assertEquals(listOf("4", "005", "5", "{rows?}", "{rows?}"), event.arguments)
        assertNull(event.keyValuePairs.single { it.key == "rows" }.value)
    }

    @Test
    fun lazyPropertiesAreEvaluatedOncePerEnabledEvent() = runBlocking {
        var calls = 0
        var fileCalls = 0
        withActivity("import", wire("batch") { ++calls }) {
            val decorated = logger.wire(wire("file") { "file-${++fileCalls}" })
            decorated.debug("Disabled")
            assertEquals(0, calls)
            decorated.info("{} {}", wire("batch"), wire("batch"))
            decorated.info("Next")
        }
        assertEquals(2, calls)
        assertEquals(listOf("1", "1"), events.first().arguments)
        assertEquals(1, events.first().fields["batch"])
        assertEquals(2, events.last().fields["batch"])
        assertEquals("file-2", events.last().fields["file"])
    }

    @Test
    fun chainsPreserveOverridesAndExplicitNulls() {
        var calls = 0
        beginActivity("work", Baseline, wire("rows") { ++calls }).use {
            val decorated = logger.wire(First, wire("rows" to 3))
            decorated.wire(Last, wire("rows" to null)).info("{}", wire("rows"))
            decorated.info("{}", wire("rows"))
        }
        assertEquals(0, calls)
        assertEquals("{rows?}", events.first().arguments.single())
        assertNull(events.first().keyValuePairs.single { it.key == "rows" }.value)
        assertEquals("last", events.first().fields["activity.event"])
        assertEquals(3, events.last().fields["rows"])
        assertEquals("first", events.last().fields["activity.event"])
        assertEquals("baseline", events.last().fields["activity.story"])
    }

    @Test
    fun composedChainsKeepTheNewestValueWhenAttached() {
        val rows = wire("rows" to 1) + wire("rows" to 2)
        beginActivity("outer", wire("rows" to 0)).use {
            beginActivity("inner", rows).use {
                logger.info("{}", wire("rows"))
            }
            logger.first.wire(rows).info("{}", wire("rows"))
            logger.wire("rows" to 1, "rows" to 2).info("{}", wire("rows"))
        }
        assertEquals(listOf(2, 2, 2), events.map { it.fields["rows"] })
    }

    @Test
    fun overriddenSuppliersAreSkipped() {
        var calls = 0
        beginActivity("import", wire("rows") { ++calls }).use {
            val decorated = logger.wire(wire("rows") { ++calls })
            decorated.wire("rows" to 3).info("{}", wire("rows"))
            decorated.atInfo().addKeyValue("rows", 4).addArgument(wire("rows")).log("{}")
        }
        assertEquals(0, calls)
        assertEquals(listOf("3", "4"), events.map { it.arguments.single() })
        assertEquals(listOf(3, 4), events.map { it.fields["rows"] })
    }

    @Test
    fun lazyFormattingAndDisabledLevels() {
        var calls = 0
        val amount = wire("amount", format = "%.2f") {
            calls++
            123.456
        }
        logger.debug("{}", amount)
        assertEquals(0, calls)
        logger.info("Total {} EUR.", amount)
        assertEquals(1, calls)
        assertEquals("123.46", events.single().arguments.single())
        assertEquals(123.456, events.single().fields["amount"])
    }

    @Test
    fun formattingFailureKeepsTheRawField() {
        logger.info("{}", wire("client.id" to 7, format = "%.2f"))
        logger.wire("client.id" to 7).info("{}", wire("client.id", format = "%q"))
        assertEquals(2, events.size)
        for (event in events) {
            assertEquals("{client.id!}", event.arguments.single())
            assertEquals(7, event.fields["client.id"])
        }
    }

    @Test
    fun missingReferencePublishesNullAndKeepsStatementPrecedence() {
        beginActivity("work", wire("rows" to 42)).use {
            logger.wire(wire("rows")).info("{} {}", wire("rows"), wire("absent"))
        }
        val event = events.single()
        assertEquals(listOf("{rows?}", "{absent?}"), event.arguments)
        assertNull(event.fields.getValue("rows"))
        assertNull(event.fields.getValue("absent"))
    }

    @Test
    fun formattingFailureAllowsAnotherFormatOnTheSameRawValue() {
        logger.info("{} {}", wire("rows" to 7, "%.2f"), wire("rows", "%03d"))
        assertEquals(listOf("{rows!}", "007"), events.single().arguments)
        assertEquals(7, events.single().fields["rows"])
    }

    @Test
    fun failedFieldsStayFailedUntilRedefined() {
        val broken = wire("rows") { throw NoSuchElementException("bad supplier") }
        beginActivity("work", wire("rows" to 42)).use {
            logger.wire(broken).info("{} {}", wire("rows"), wire("rows"))
            logger.info("{} {} {} {}", broken, wire("rows"), wire("rows" to null), wire("rows"))
        }
        assertEquals(listOf("{rows!}", "{rows!}"), events.first().arguments)
        assertEquals(listOf("{rows!}", "{rows!}", "{rows?}", "{rows?}"), events.last().arguments)
        assertNull(events.first().fields.getValue("rows"))
        assertNull(events.last().fields.getValue("rows"))
    }

    @Test
    fun supplierFailureStillEmitsTheEvent() {
        logger.info("Total {} EUR.", wire("amount", format = "%.2f") { error("failed") })
        val event = events.single()
        assertEquals("{amount!}", event.arguments.single())
        assertTrue("amount" in event.fields)
        assertNull(event.fields["amount"])
    }
}
