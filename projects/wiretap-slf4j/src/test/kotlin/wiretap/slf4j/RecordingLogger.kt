package wiretap.slf4j

import org.slf4j.Logger
import org.slf4j.event.Level
import org.slf4j.event.LoggingEvent
import org.slf4j.helpers.NOPLogger
import org.slf4j.spi.DefaultLoggingEventBuilder
import org.slf4j.spi.LoggingEventAware

// Capture the event exactly as a backend would receive it.
internal class RecordingLogger : Logger by NOPLogger.NOP_LOGGER, LoggingEventAware {
    val events = mutableListOf<LoggingEvent>()

    override fun isInfoEnabled() = true
    override fun isWarnEnabled() = true
    override fun isEnabledForLevel(level: Level) = level == Level.INFO || level == Level.WARN
    override fun makeLoggingEventBuilder(level: Level) = DefaultLoggingEventBuilder(this, level)

    override fun log(event: LoggingEvent) {
        events.add(event)
    }
}

internal val LoggingEvent.fields get() = keyValuePairs.orEmpty().associate { it.key to it.value }
