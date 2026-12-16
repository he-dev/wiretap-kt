package wiretap.slf4j.core

import org.slf4j.Logger
import wiretap.slf4j.util.PropertyLogger
import wiretap.data.LogEventProperty
import wiretap.data.LogEventProperty.Companion.Zombie

/** Enables Wiretap by initializing an empty [PropertyLogger]. */
val Logger.wired: Logger
    get() = wire()

/** Adds [LogEventProperty] to the current logger. */
fun Logger.wire(vararg properties: LogEventProperty): Logger {
    val logger = this as? PropertyLogger
    if (properties.isEmpty()) {
        return logger ?: PropertyLogger(this, Zombie)
    }

    // core: Extend the existing chain in declaration.
    var head = logger?.lastProperty ?: Zombie
    for (property in properties) {
        head = when (head) {
            Zombie -> property
            else -> head + property
        }
    }
    return PropertyLogger(logger?.logger ?: this, head)
}

// Require one pair so that wire() remains unambiguous.
fun Logger.wire(first: Pair<String, Any?>, vararg rest: Pair<String, Any?>): Logger {
    var properties = LogEventProperty(first)
    for (field in rest) {
        properties += LogEventProperty(field)
    }
    return wire(properties)
}
