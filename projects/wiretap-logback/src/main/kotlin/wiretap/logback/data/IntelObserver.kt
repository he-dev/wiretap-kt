package wiretap.logback.data

import ch.qos.logback.classic.spi.ILoggingEvent
import io.reactivex.rxjava3.functions.Consumer
import wiretap.data.Activity
import wiretap.data.Ended
import wiretap.data.Intel
import wiretap.logback.core.property
import wiretap.logback.core.propertyOrNull

/** Groups durations by event for ended activities matching both names. */
class IntelObserver(
    private val loggerName: String,
    private val activityName: String,
) : Intel(), Consumer<ILoggingEvent> {
    override fun accept(event: ILoggingEvent) {
        if (event.loggerName == loggerName &&
            event.propertyOrNull<String?>(Activity.About.name) == activityName &&
            event.propertyOrNull<String?>(Activity.Status.name) == Ended.value
        ) {
            val label = event.property<String>(Activity.Event.name)
            val durationMs = event.property<Long>(Activity.DurationMs.name)
            countItem(label, durationMs.toDouble())
        }
    }
}
