package wiretap.data

/** Provides fixed activity values for the event and the properties resolved so far. */
data class LogEventContext(
    val elapsedMs: Long? = null,
    val depth: Int? = null,
    val path: List<String>? = null,
    val properties: Map<String, LogEventPropertyValue> = emptyMap(),
) {
    operator fun get(name: String): Any? = properties[name]?.raw
    operator fun get(property: LogEventProperty): Any? = this[property.name]
    operator fun contains(name: String): Boolean = name in properties
}