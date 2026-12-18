package wiretap.data

import kotlin.math.sqrt

/** Represents an immutable snapshot of sample statistics with durations in milliseconds. */
data class Welford(
    val count: Long = 0L,
    val durationMs: Double = 0.0,
    val meanMs: Double = 0.0,
    private val m2: Double = 0.0,
) {
    val variance: Double?
        get() = if (count < 2) null else m2 / (count - 1)

    val stdDev: Double? get() = variance?.let(::sqrt)

    val throughputMs: Double
        get() = if (durationMs > 0) count / durationMs else 0.0

    operator fun plus(ms: Double): Welford {
        val nextCount = count + 1
        val delta = ms - meanMs
        val nextMean = meanMs + delta / nextCount
        return Welford(
            count = nextCount,
            durationMs = durationMs + ms,
            meanMs = nextMean,
            m2 = m2 + delta * (ms - nextMean),
        )
    }
}
