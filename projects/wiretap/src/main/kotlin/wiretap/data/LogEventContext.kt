package wiretap.data

/** Activity values are fixed for the event. Properties reflect values resolved so far. */
data class LogEventContext(
    val elapsedMs: Long? = null,
    val depth: Int? = null,
    val path: List<String>? = null,
    val properties: Map<String, LogEventPropertyValue> = emptyMap(),
) {
    operator fun get(name: String): Any? = properties[name]?.raw
    operator fun contains(name: String): Boolean = name in properties
}