package wiretap.data

import kotlin.test.*

class BenchmarkTest {
    @Test
    fun countsEachSampleOnceAndGroupsLabelsIgnoringCase() {
        val stats = Benchmark()
        val sample = stats.measure()
        sample.countAs("ok")
        assertFailsWith<IllegalStateException> { sample.countAs("bad") }
        sample.close()
        sample.close()
        assertFailsWith<IllegalStateException> { sample.countAs("late") }
        val previousTotal = stats.total
        val previousLabel = stats["ok"]
        assertEquals(42, stats.measure { countAs("OK"); 42 })
        assertFailsWith<IllegalArgumentException> { stats.measure { countAs("bad"); require(false) } }
        stats.measure { Unit }
        assertEquals(1L, previousTotal.count)
        assertEquals(1L, previousLabel.count)
        assertEquals(2L, stats["ok"].count)
        assertEquals(4L, stats.total.count)
        assertEquals(0.5, stats.ratio("ok"))
        assertEquals(2.0, stats.ratio("OK", "bad"))
        assertFailsWith<NoSuchElementException> { stats["unknown"] }
    }
}
