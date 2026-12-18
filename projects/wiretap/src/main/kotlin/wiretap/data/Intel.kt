package wiretap.data

import kotlin.time.TimeSource
import kotlin.time.DurationUnit

open class Intel {
    private val labels = sortedMapOf<String, Welford>(String.CASE_INSENSITIVE_ORDER)
    private var accumulated = Welford()

    @get:Synchronized
    val total: Welford get() = accumulated

    @Synchronized
    operator fun get(label: String): Welford = labels.getValue(label)

    @Synchronized
    fun ratio(label: String, relativeTo: String? = null): Double? {
        val count = labels.getValue(label).count
        val base = (relativeTo?.let { labels.getValue(it) } ?: accumulated).count
        return if (base == 0L) {
            null
        } else {
            count.toDouble() / base
        }
    }

    fun measure() = Sample(this)

    inline fun <R> measure(block: Sample.() -> R): R = measure().use { it.block() }

    @Synchronized
    fun countItem(label: String?, durationMs: Double) {
        accumulated += durationMs
        if (label != null) {
            labels[label] = (labels[label] ?: Welford()) + durationMs
        }
    }

    class Sample internal constructor(private val intel: Intel) : AutoCloseable {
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
            intel.countItem(label, start.elapsedNow().toDouble(DurationUnit.MILLISECONDS))
        }
    }
}
