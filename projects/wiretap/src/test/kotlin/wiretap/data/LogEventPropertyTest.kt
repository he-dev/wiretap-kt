package wiretap.data

import kotlin.test.*
import wiretap.core.wire

class LogEventPropertyTest {
    @Test
    fun rejectsFormattingAPropertyChain() {
        val chain = wire("rows" to 42) + wire("amount" to 123.456)
        assertFailsWith<IllegalStateException> { chain.withFormat("%.2f") }
    }

    @Test
    fun preservesIndividualFormatsWhenCombiningProperties() {
        val rows = wire("rows") { 42 }
        val chain = rows.withFormat("%04d") + wire("amount" to 123.456).withFormat("%.2f")
        assertNull(rows.format)
        assertEquals(listOf("%.2f", "%04d"), chain.map { it.format })
    }

    @Test
    fun preservesNewestFirstOrderWhenCombiningTwoChains() {
        val left = wire("a" to 1) + wire("b" to 2)
        val right = wire("c" to 3) + wire("d" to 4)
        assertEquals(listOf("d", "c", "b", "a"), (left + right).map { it.name })
        assertEquals(listOf("d", "c"), right.map { it.name })
    }
}
