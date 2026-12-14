package wiretap

import kotlin.test.*
import wiretap.core.*
import wiretap.data.*
import wiretap.data.LogEventProperty.Companion.Zombie
import wiretap.util.contains
import wiretap.util.get
import wiretap.util.set

class LogEventPropertyTest {
    @Test
    fun contextOperatorsUseOnlyThePropertyName() {
        val context = mutableMapOf<String, Any?>()
        val rows = wire("rows") { fail("Lookup must not evaluate the supplier") }
        val reference = wire("rows")
        assertTrue(rows !in context)
        context[rows] = null
        assertTrue(reference in context)
        assertNull(context[reference])
        context["rows"] = 42
        assertEquals(42, context[rows])
        context[reference] = 7
        assertEquals(7, context["rows"])
        assertEquals(1, context.size)
    }

    @Test
    fun formattingPreservesTheChainAndSupplier() {
        val event = ActivityEvent("custom")
        val linked = Baseline + event
        val formatted = linked.format("%s")
        assertEquals("activity.event", formatted.name)
        assertEquals(event.value, LogEventContext().evaluate(formatted) { fail(it) })
        assertSame(event.getValue, formatted.getValue)
        assertSame(Baseline, formatted.previous)
        assertEquals("%s", formatted.format)
        assertNull(linked.format)
        assertNull(event.previous)
    }

    @Test
    fun chainsShareTheirTailAndIterateNewestFirst() {
        val base = Baseline + First
        val success = base + LastEvent + Okay
        val failure = base + Fail
        assertEquals(listOf("okay", "last", "first", "baseline"), success.map { LogEventContext().evaluate(it) { fail(it) } })
        assertSame(base, success.previous?.previous)
        assertSame(base, failure.previous)
        assertNull(First.previous)
        assertNull(Okay.previous)
    }

    @Test
    fun onlyZombieIsEmpty() {
        assertTrue(Zombie.none())
        assertSame(First, First.single())
        val sameName = wire("zombie")
        assertSame(sameName, sameName.single())
        val head = Zombie + First
        assertSame(Zombie, head.previous)
        assertSame(head, head.single())
        assertSame(head, head + Zombie)
    }

    @Test
    fun plusAcceptsACompositionAndSharesTheExistingTail() {
        val base = Baseline + wire("rows" to 3)
        val status = LastEvent + Okay
        val combined = base + status
        assertSame(base, combined.previous?.previous)
        assertSame(LastEvent, status.previous)
        assertEquals(setOf("last", "okay", 3, "baseline"), combined.map { LogEventContext().evaluate(it) { fail(it) } }.toSet())
        assertSame(Zombie, (Zombie + status).previous?.previous)
        assertSame(base, (base + (Zombie + Okay)).previous)
    }
}
