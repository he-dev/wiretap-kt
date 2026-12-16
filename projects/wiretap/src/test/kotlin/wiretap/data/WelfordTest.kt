package wiretap.data

import kotlin.test.*

class WelfordTest {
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
}
