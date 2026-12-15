package wiretap.logback.core

import ch.qos.logback.classic.spi.ILoggingEvent

/**
 * Return null for a missing key. Throw [ClassCastException] if the first matching
 * value has the wrong type, including null when [T] is non-nullable.
 */
inline fun <reified T> ILoggingEvent.propertyOrDefault(name: String): T? {
    val pair = keyValuePairs?.firstOrNull { it.key == name } ?: return null
    return checkedProperty<T>(name, pair.value)
}

/**
 * Throw [NoSuchElementException] for a missing key and [ClassCastException] if
 * the first matching value has the wrong type. A stored null requires a nullable [T].
 */
inline fun <reified T> ILoggingEvent.property(name: String): T {
    val pair = keyValuePairs?.firstOrNull { it.key == name }
        ?: throw NoSuchElementException("Missing property '$name' in [$loggerName] $formattedMessage")
    return checkedProperty<T>(name, pair.value)
}

@PublishedApi
internal inline fun <reified T> ILoggingEvent.checkedProperty(name: String, value: Any?): T {
    if (value is T) return value
    val expected = T::class.qualifiedName ?: T::class.java.name
    val actual = value?.let { it::class.qualifiedName ?: it.javaClass.name } ?: "null"
    throw ClassCastException("Property '$name' expected $expected, got $actual in [$loggerName] $formattedMessage")
}

/** Return true if the key is present, even when its value is null. */
fun ILoggingEvent.propertyExists(name: String): Boolean =
    keyValuePairs?.any { it.key == name } == true
