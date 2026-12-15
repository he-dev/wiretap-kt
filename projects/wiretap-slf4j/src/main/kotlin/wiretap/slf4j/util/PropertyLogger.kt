package wiretap.slf4j.util

import org.slf4j.Logger
import org.slf4j.Marker
import org.slf4j.event.KeyValuePair
import org.slf4j.event.Level
import org.slf4j.event.LoggingEvent
import org.slf4j.helpers.AbstractLogger
import org.slf4j.helpers.Reporter
import org.slf4j.spi.LoggingEventAware
import org.slf4j.spi.LoggingEventBuilder
import wiretap.data.ActivityScope
import wiretap.data.Activity
import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
import wiretap.data.LogEventProperty.Companion.Zombie
import wiretap.data.LogEventPropertyValue
import wiretap.util.contains
import wiretap.util.renderCatching
import kotlin.collections.iterator

internal class PropertyLogger(
    val delegate: Logger,
    // The newest node is the first one we visit. Zombie alone means the chain is empty.
    val lastProperty: LogEventProperty = Zombie,
) : AbstractLogger(), LoggingEventAware {
    override fun getName() = delegate.name
    override fun getFullyQualifiedCallerName() = javaClass.name

    override fun isTraceEnabled() = delegate.isTraceEnabled
    override fun isDebugEnabled() = delegate.isDebugEnabled
    override fun isInfoEnabled() = delegate.isInfoEnabled
    override fun isWarnEnabled() = delegate.isWarnEnabled
    override fun isErrorEnabled() = delegate.isErrorEnabled

    override fun isTraceEnabled(marker: Marker?) = delegate.isTraceEnabled(marker)
    override fun isDebugEnabled(marker: Marker?) = delegate.isDebugEnabled(marker)
    override fun isInfoEnabled(marker: Marker?) = delegate.isInfoEnabled(marker)
    override fun isWarnEnabled(marker: Marker?) = delegate.isWarnEnabled(marker)
    override fun isErrorEnabled(marker: Marker?) = delegate.isErrorEnabled(marker)

    // SLF4J's default fluent builder calls log(event) on this decorator.
    // Forward its key-value pairs so wire("name") can resolve them before dispatch.
    override fun log(event: LoggingEvent) {
        // Build the outgoing event on the delegate. Using our own builder here
        // would send the completed event straight back into this method.
        val builder = delegate.makeLoggingEventBuilder(event.level)
        event.markers?.forEach { builder.addMarker(it) }
        emit(builder, event.message, event.argumentArray, event.throwable, event.keyValuePairs)
    }

    // For ordinary calls like logger.info("Read {}", rows), SLF4J's AbstractLogger
    // checks the level and separates any marker and trailing cause from the arguments.
    override fun handleNormalizedLoggingCall(
        level: Level,
        marker: Marker?,
        message: String?,
        arguments: Array<out Any?>?,
        cause: Throwable?,
    ) {
        val builder = delegate.makeLoggingEventBuilder(level)
        if (marker != null) {
            builder.addMarker(marker)
        }
        emit(builder, message, arguments, cause)
    }

    // Classic and fluent calls share the same per-event context.
    private fun emit(
        builder: LoggingEventBuilder,
        message: String?,
        arguments: Array<out Any?>?,
        cause: Throwable?,
        keyValues: List<KeyValuePair>? = null,
    ) {
        val activity = ActivityScope.current()
        val elapsedMs = activity?.elapsedMs
        val values = mutableMapOf<String, LogEventPropertyValue>()

        // All suppliers see the same clock reading and the values resolved so far.
        val depth = activity?.depth
        val path = activity?.path

        // For duplicate SLF4J keys, the last fluent value wins.
        for (pair in keyValues.orEmpty()) {
            val property = LogEventProperty(pair.key to pair.value)
            val (name, value) = property.renderCatching(LogEventContext(elapsedMs, depth, path, values))
            values[name] = value
            if (value.error != null) {
                Reporter.warn("Wiretap could not render '$name': ${value.error}")
            }
        }

        // Visit statement properties before activity properties, newest first in each.
        for (property in sequenceOf(lastProperty, activity?.properties ?: Zombie).flatten()) {
            // First property wins. Skip the supplier if a higher-priority source already set this key.
            if (property in values) {
                continue
            }
            val (name, value) = property.renderCatching(LogEventContext(elapsedMs, depth, path, values))
            values[name] = value
            if (value.error != null) {
                Reporter.warn("Wiretap could not render '$name': ${value.error}")
            }
        }

        // Arguments can replace an earlier value or refer to it with a different format.
        for (argument in arguments.orEmpty()) {
            if (argument !is LogEventProperty) {
                builder.addArgument(argument)
                continue
            }
            val (name, value) = argument.renderCatching(LogEventContext(elapsedMs, depth, path, values))
            // A reference can carry the original failure. Warn only once for that exception.
            if (value.error != null && value.error !== values[name]?.error) {
                Reporter.warn("Wiretap could not render '$name': ${value.error}")
            }
            values[name] = value
            builder.addArgument(value.formatted)
        }

        // Either timing key suppresses automatic elapsed time, even when its value is null.
        if (activity != null && Activity.DurationMs !in values && Activity.ElapsedMs !in values) {
            builder.addKeyValue(Activity.ElapsedMs.name, elapsedMs)
        }

        // SLF4J appends duplicates, so publish each final raw value just once.
        for ((key, value) in values) {
            builder.addKeyValue(key, value.raw)
        }
        if (cause != null) {
            builder.setCause(cause)
        }
        builder.log(message)
    }
}
