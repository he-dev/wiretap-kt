package wiretap.slf4j

import org.slf4j.Logger
import org.slf4j.Marker
import org.slf4j.event.KeyValuePair
import org.slf4j.event.Level
import org.slf4j.event.LoggingEvent
import org.slf4j.helpers.AbstractLogger
import org.slf4j.helpers.Reporter
import org.slf4j.spi.LoggingEventAware
import org.slf4j.spi.LoggingEventBuilder
import wiretap.data.Activity
import wiretap.data.LogEventContext
import wiretap.util.contains
import wiretap.core.evaluate
import wiretap.core.resolve
import wiretap.util.set
import wiretap.data.LogEventProperty
import wiretap.data.LogEventProperty.Companion.Zombie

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
        val fields = mutableMapOf<String, Any?>()
        val context = LogEventContext(properties = fields)

        // SLF4J has already evaluated fluent values. The last entry for a key wins.
        for (pair in keyValues.orEmpty()) {
            fields[pair.key] = pair.value
        }

        // Each chain runs newest first. Skip references and shadowed suppliers,
        // including those shadowed by an explicit null.
        for (property in lastProperty) {
            if (property.getValue != null && property !in fields) {
                fields[property] = context.evaluate(property, Reporter::warn)
            }
        }

        for (property in context.activity?.properties ?: Zombie) {
            if (property.getValue != null && property !in fields) {
                fields[property] = context.evaluate(property, Reporter::warn)
            }
        }

        // A later wire("rows") sees the raw value of an earlier wire("rows" to 5).
        // Only the message gets the formatted value.
        for (argument in arguments.orEmpty()) {
            val (value, property) = context.resolve(argument, Reporter::warn)
            builder.addArgument(value)
            if (property != null) {
                fields += property
            }
        }

        // Duration suppresses automatic elapsed time. Explicit nulls count as supplied.
        if (context.activity != null && Activity.DurationMs !in fields && Activity.ElapsedMs !in fields) {
            fields[Activity.ElapsedMs] = context.elapsedMs
        }

        // SLF4J appends duplicate keys, so give it each final key exactly once.
        for ((key, value) in fields) {
            builder.addKeyValue(key, value)
        }
        if (cause != null) {
            builder.setCause(cause)
        }
        // The delegate handles placeholder substitution and dispatch to the backend.
        builder.log(message)
    }
}
