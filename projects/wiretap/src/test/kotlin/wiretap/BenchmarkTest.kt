package wiretap

import kotlin.test.*
import wiretap.data.Benchmark
import wiretap.data.Welford

class BenchmarkTest {
    @Test
    fun computesSampleStatisticsWithoutChangingEarlierSnapshots() {
        val empty = Welford()
        assertNull(empty.variance)
        assertEquals(0.0, empty.throughputMs)
        val first = empty + 1.0
        val stats = first + 3.0 + 5.0
        assertEquals(0L, empty.count)
        assertNull(first.stdDev)
        assertEquals(3L, stats.count)
        assertEquals(3.0, stats.meanMs)
        assertEquals(9.0, stats.durationMs)
        assertEquals(4.0, stats.variance)
        assertEquals(2.0, stats.stdDev)
        assertEquals(1.0 / 3, stats.throughputMs)
    }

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
