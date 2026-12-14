package wiretap

import kotlin.test.*
import wiretap.data.Benchmark
import wiretap.data.Welford

class BenchmarkTest {
    @Test
    fun statistics() {
        val stats = Welford()
        assertNull(stats.variance)
        assertEquals(0.0, stats.throughputMs)
        stats.add(1.0)
        assertNull(stats.stdDev)
        stats.add(3.0)
        stats.add(5.0)
        assertEquals(3.0, stats.meanMs)
        assertEquals(9.0, stats.durationMs)
        assertEquals(4.0, stats.variance)
        assertEquals(2.0, stats.stdDev)
        assertEquals(1.0 / 3, stats.throughputMs)
    }

    @Test
    fun samples() {
        val stats = Benchmark()
        val sample = stats.measure()
        sample.countAs("ok")
        assertFailsWith<IllegalStateException> { sample.countAs("bad") }
        sample.close()
        sample.close()
        assertFailsWith<IllegalStateException> { sample.countAs("late") }
        assertEquals(42, stats.measure { countAs("OK"); 42 })
        assertFailsWith<IllegalArgumentException> { stats.measure { countAs("bad"); require(false) } }
        stats.measure { Unit }
        assertEquals(4L, stats.total.count)
        assertEquals(0.5, stats.ratio("ok"))
        assertEquals(2.0, stats.ratio("OK", "bad"))
        assertFailsWith<NoSuchElementException> { stats["unknown"] }
    }
}
