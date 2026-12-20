package wiretap.logback.data

import ch.qos.logback.classic.spi.ILoggingEvent
import io.reactivex.rxjava3.functions.Consumer

/**
 * Records log-events in arrival order. Can be limited by [capacity].
 *
 * A single Wiretap subscription delivers events sequentially. Once delivery
 * has finished, readers can inspect the buffer without locks or snapshots.
 */
class LogEventBuffer(
    private val capacity: Int = Int.MAX_VALUE,
) : AbstractList<ILoggingEvent>(), Consumer<ILoggingEvent> {
    init {
        require(capacity > 0) { "Capacity must be positive." }
    }

    private val events = ArrayDeque<ILoggingEvent>()

    override val size: Int get() = events.size

    override fun get(index: Int): ILoggingEvent = events[index]

    override fun accept(event: ILoggingEvent) {
        if (events.size == capacity) {
            events.removeFirst()
        }
        events.addLast(event)
    }
}
