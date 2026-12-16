package wiretap.data

/**
 * Represents a single field or the newest node of a property chain.
 * Iteration follows [previous] from newest to oldest.
 */
open class LogEventProperty(
    val name: String,
    val format: String? = null,
    val getValue: LogEventContext.() -> Any?,
    val previous: LogEventProperty? = null,
) : Iterable<LogEventProperty> {

    /**
     * Returns a copy that applies [pattern] to the message placeholder and preserves the raw value.
     * @throws IllegalStateException if this property has a predecessor.
     */
    fun withFormat(pattern: String): LogEventProperty {
        check(previous == null) { "Only a single property can be formatted. Apply withFormat before combining properties." }
        return LogEventProperty(name, pattern, getValue)
    }

    override fun iterator(): Iterator<LogEventProperty> =
        generateSequence(this) { it.previous }.iterator()

    /** Returns a new [LogEventProperty] with [property] appended at the end by oldest first to maintain their order. */
    operator fun plus(property: LogEventProperty): LogEventProperty =
        LogEventProperty(
            property.name,
            property.format,
            property.getValue,
            property.previous?.let { this + it } ?: this,
        )
}

data class LogEventPropertyValue(
    val raw: Any?,
    val formatted: String,
    val error: Throwable? = null,
) {
    companion object {
        fun missing(name: String) = LogEventPropertyValue(null, "{$name?}")
        fun invalid(name: String, raw: Any?, error: Throwable) = LogEventPropertyValue(raw, "{$name!}", error)
    }
}
