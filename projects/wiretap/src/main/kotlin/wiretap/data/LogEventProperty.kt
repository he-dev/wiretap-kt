package wiretap.data


/**
 * A single field or the newest node of a property chain.
 * Iteration follows [previous] from newest to oldest, stopping before [Zombie].
 */
open class LogEventProperty(
    val name: String,
    val format: String? = null,
    val getValue: LogEventContext.() -> Any?,
    val previous: LogEventProperty? = null,
) : Iterable<LogEventProperty> {

    // A constant uses the same path as a supplier, including an explicit null.
    constructor(field: Pair<String, Any?>, format: String? = null) :
            this(field.first, format, { field.second })

    // Only the shared root is empty. Standalone properties still yield themselves.
    override fun iterator(): Iterator<LogEventProperty> =
        generateSequence(this) { it.previous }
            .takeWhile { it !== Zombie }
            .iterator()

    // A composed chain must have the same precedence as adding its properties one at a time.
    operator fun plus(property: LogEventProperty): LogEventProperty =
        when (property) {
            Zombie -> this
            else -> when (property.previous) {
                // One new node shares the entire left chain. Predefined properties stay reusable.
                null, Zombie -> LogEventProperty(property.name, property.format, property.getValue, this)
                else -> {
                    // Prepend oldest first so the newest definition still wins.
                    var head = this
                    for (node in property.toList().asReversed()) {
                        head = LogEventProperty(node.name, node.format, node.getValue, head)
                    }
                    head
                }
            }
        }

    companion object {
        val Zombie = LogEventProperty("zombie", getValue = { null })
    }
}

/** Change the message format while retaining the supplier and the linked properties. */
fun LogEventProperty.withFormat(pattern: String) =
    LogEventProperty(name, pattern, getValue, previous)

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
