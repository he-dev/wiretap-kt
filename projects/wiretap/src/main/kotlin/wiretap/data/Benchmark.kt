package wiretap.data

import kotlin.time.TimeSource
import kotlin.time.DurationUnit

class Benchmark {
    private val labels = sortedMapOf<String, Welford>(String.CASE_INSENSITIVE_ORDER)
    val total = Welford()

    @Synchronized
    operator fun get(label: String): Welford = labels.getValue(label)

    @Synchronized
    fun ratio(label: String, relativeTo: String? = null): Double? {
        val count = this[label].count
        val base = (relativeTo?.let { this[it] } ?: total).count
        return if (base == 0L) {
            null
        } else {
            count.toDouble() / base
        }
    }

    fun measure() = Sample(this)

    inline fun <R> measure(block: Sample.() -> R): R = measure().use { it.block() }

    @Synchronized
    private fun record(label: String?, ms: Double) {
        total.add(ms)
        if (label != null) {
            labels.getOrPut(label) { Welford() }.add(ms)
        }
    }

    class Sample internal constructor(private val benchmark: Benchmark) : AutoCloseable {
        private val start = TimeSource.Monotonic.markNow()
        private var label: String? = null
        private var closed = false

        @Synchronized
        fun countAs(label: String) {
            check(!closed) { "Sample already closed" }
            check(this.label == null) { "Already classified as ${this.label}" }
            this.label = label
        }

        @Synchronized
        override fun close() {
            if (closed) {
                return
            }
            closed = true
            benchmark.record(label, start.elapsedNow().toDouble(DurationUnit.MILLISECONDS))
        }
    }
}
