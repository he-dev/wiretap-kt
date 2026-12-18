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
import wiretap.core.wire
import wiretap.data.ActivityScope
import wiretap.data.Activity
import wiretap.data.Ended
import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
import wiretap.data.LogEventPropertyValue
import wiretap.util.renderCatching
import kotlin.collections.iterator

class PropertyLogger(
    private val logger: Logger,
    private val lastProperty: LogEventProperty? = null,
) : AbstractLogger(), LoggingEventAware {
    init {
        require(logger !is PropertyLogger) {
            "PropertyLogger cannot wrap another PropertyLogger. This is most likely cause by using .wired multiple times."
        }
    }

    /** Returns a new logger whose added properties take precedence over existing ones. */
    operator fun plus(property: LogEventProperty): PropertyLogger =
        PropertyLogger(logger, lastProperty?.plus(property) ?: property)

    override fun getName(): String? = logger.name
    override fun getFullyQualifiedCallerName(): String = javaClass.name

    override fun isTraceEnabled() = logger.isTraceEnabled
    override fun isDebugEnabled() = logger.isDebugEnabled
    override fun isInfoEnabled() = logger.isInfoEnabled
    override fun isWarnEnabled() = logger.isWarnEnabled
    override fun isErrorEnabled() = logger.isErrorEnabled

    override fun isTraceEnabled(marker: Marker?) = logger.isTraceEnabled(marker)
    override fun isDebugEnabled(marker: Marker?) = logger.isDebugEnabled(marker)
    override fun isInfoEnabled(marker: Marker?) = logger.isInfoEnabled(marker)
    override fun isWarnEnabled(marker: Marker?) = logger.isWarnEnabled(marker)
    override fun isErrorEnabled(marker: Marker?) = logger.isErrorEnabled(marker)

    // SLF4J's default fluent builder calls log(event) on this decorator.
    // Forward its key-value pairs so wire("name") can resolve them before dispatch.
    override fun log(event: LoggingEvent) {
        // Build the outgoing event on the delegate. Using our own builder here
        // would send the completed event straight back into this method.
        val builder = logger.makeLoggingEventBuilder(event.level)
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
        val builder = logger.makeLoggingEventBuilder(level)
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

        // meta: SLF4J appends duplicates, so we keep a map of what properties have already been added to ensure their uniqueness.
        val values = mutableMapOf<String, LogEventPropertyValue>()

        // All suppliers see the same clock reading and the values resolved so far.
        val context = LogEventContext(elapsedMs, activity?.depth, activity?.path, values)

        val onError = { name: String, error: Exception ->
            Reporter.warn("Wiretap could not render '$name': $error")
        }

        // note: For duplicate SLF4J keys, the last fluent value wins.
        for (pair in keyValues.orEmpty()) {
            values += wire(pair.key to pair.value).renderCatching(context, onError)
        }

        val properties = sequenceOf(lastProperty, activity?.properties, activity?.state)
            .filterNotNull()
            .flatten()

        for (property in properties) {
            // core: Properties are visited in descending priority. Suppress evaluating ones that have already been added.
            if (property !in values) {
                values += property.renderCatching(context, onError)
            }
        }

        for (argument in arguments.orEmpty()) {
            when (argument) {
                is LogEventProperty -> {
                    val (name, value) = argument.renderCatching(context, onError)
                    builder.addArgument(value.formatted)

                    // core: Updates the property if some idiot decides to give it a new value later via arguments.
                    // logger.wire("amount" to 100).info("Amount: {}", wire("amount" to 200))
                    values[name] = value
                }

                else -> builder.addArgument(argument)
            }
        }

        if (elapsedMs != null) {
            val timing = if (context[Activity.Status] == Ended.value) {
                Activity.DurationMs
            } else {
                Activity.ElapsedMs
            }

            // note: SLF4J allows duplicate keys. Keep the explicit value so the event contains only one value for this key.
            // TODO: Consider an option to prevent callers from overriding built-in activity properties.
            if (timing !in values) {
                builder.addKeyValue(timing.name, elapsedMs)
            }
        }

        for ((key, value) in values) {
            builder.addKeyValue(key, value.raw)
        }
        if (cause != null) {
            builder.setCause(cause)
        }
        builder.log(message)
    }

    private companion object {
        /** Checks whether the map already contains the specified property by name. */
        operator fun Map<String, Any?>.contains(property: LogEventProperty): Boolean =
            property.name in this
    }
}
