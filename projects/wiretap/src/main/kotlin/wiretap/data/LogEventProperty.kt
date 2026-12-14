package wiretap.data

/**
 * A single field or the newest node of a property chain.
 * Iteration follows [previous] from newest to oldest, stopping before [Zombie].
 */
open class LogEventProperty(
    val name: String,
    val format: String? = null,
    // If getValue is absent, read the property from the context.
    // Otherwise, use its result, including null.
    val getValue: (LogEventContext.() -> Any?)? = null,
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

    // Compose distinct keys. A chain on the right is consumed in iteration order.
    operator fun plus(property: LogEventProperty): LogEventProperty =
        when (property) {
            Zombie -> this
            else -> when (property.previous) {
                // One new node shares the entire left chain. Predefined properties stay reusable.
                null, Zombie -> LogEventProperty(property.name, property.format, property.getValue, this)
                else -> {
                    // Prepending reverses the right chain. Use distinct keys within a composition.
                    var head = this
                    for (node in property) {
                        head = LogEventProperty(node.name, node.format, node.getValue, head)
                    }
                    head
                }
            }
        }

    companion object {
        val Zombie = LogEventProperty("zombie")
    }
}
