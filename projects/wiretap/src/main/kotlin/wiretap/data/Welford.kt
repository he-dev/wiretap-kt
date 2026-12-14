package wiretap.data

import kotlin.math.sqrt

/** Streaming sample statistics. Durations are measured in milliseconds. */
class Welford {
    private var m2 = 0.0
    @get:Synchronized var count = 0L
        private set
    @get:Synchronized var durationMs = 0.0
        private set
    @get:Synchronized var meanMs = 0.0
        private set

    @get:Synchronized val variance: Double?
        get() = if (count < 2) {
            null
        } else {
            m2 / (count - 1)
        }
    val stdDev: Double? get() = variance?.let(::sqrt)
    @get:Synchronized val throughputMs: Double
        get() = if (durationMs > 0) {
            count / durationMs
        } else {
            0.0
        }

    @Synchronized
    internal fun add(ms: Double) {
        durationMs += ms
        count++
        val delta = ms - meanMs
        meanMs += delta / count
        m2 += delta * (ms - meanMs)
    }
}
