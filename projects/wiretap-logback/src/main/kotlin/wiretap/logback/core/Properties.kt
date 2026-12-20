package wiretap.logback.core

import ch.qos.logback.classic.spi.ILoggingEvent

/** Returns true if the key is present, even when its value is null. */
fun ILoggingEvent.propertyExists(name: String): Boolean =
    keyValuePairs?.any { it.key == name } == true

/**
 * Returns null for a missing key. Throws [ClassCastException] if the first matching
 * value has the wrong type, including null when [T] is non-nullable.
 */
inline fun <reified T> ILoggingEvent.propertyOrNull(name: String): T? {
    val pair = keyValuePairs?.firstOrNull { it.key == name } ?: return null
    return requireSameType<T>(name, pair.value)
}

/**
 * Throws [NoSuchElementException] for a missing key and [ClassCastException] if
 * the first matching value has the wrong type. A stored null requires a nullable [T].
 */
inline fun <reified T> ILoggingEvent.property(name: String): T {
    val pair = keyValuePairs?.firstOrNull { it.key == name }
        ?: throw NoSuchElementException("Missing property '$name' in [$loggerName] $formattedMessage")
    return requireSameType<T>(name, pair.value)
}

// util: Ensures that the specified property type matches its actual type.
@PublishedApi
internal inline fun <reified T> ILoggingEvent.requireSameType(name: String, value: Any?): T {
    if (value is T) return value
    val expected = T::class.qualifiedName ?: T::class.java.name
    val actual = value?.let { it::class.qualifiedName ?: it.javaClass.name } ?: "null"
    throw ClassCastException("Property '$name' expected $expected, got $actual in [$loggerName] $formattedMessage")
}

