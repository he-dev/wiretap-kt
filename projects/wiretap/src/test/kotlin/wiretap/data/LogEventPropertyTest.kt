package wiretap.data

import kotlin.test.*
import wiretap.core.wire

class LogEventPropertyTest {
    class PlusTest {
        @Test
        fun preservesPropertyValues() {
            val rows = wire("rows") { 42 }.withFormat("%04d")
            val amount = wire("amount" to 123.456).withFormat("%.2f")

            val combined = (rows + amount).associateBy { it.name }

            assertEquals(setOf(rows.name, amount.name), combined.keys)
            for (original in listOf(rows, amount)) {
                val property = combined.getValue(original.name)
                assertEquals(original.format, property.format)
                assertSame(original.getValue, property.getValue)
            }
        }

        @Test
        fun preservesNewestFirstOrderWhenCombiningTwoChains() {
            val left = wire("a" to 1) + wire("b" to 2)
            val right = wire("c" to 3) + wire("d" to 4)

            assertEquals(listOf("d", "c", "b", "a"), (left + right).map { it.name })
        }
    }

    class WithFormatTest {
        @Test
        fun rejectsFormattingAPropertyChain() {
            val chain = wire("rows" to 42) + wire("amount" to 123.456)

            assertFailsWith<IllegalStateException> { chain.withFormat("%.2f") }
        }
    }
}
