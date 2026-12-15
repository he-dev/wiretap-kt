// Core also has a Wiring.kt in this package. The JVM needs distinct class names.
@file:JvmName("Slf4jWiringKt")

package wiretap.core

import org.slf4j.Logger
import util.PropertyLogger
import wiretap.data.LogEventProperty
import wiretap.data.LogEventProperty.Companion.Zombie

/** Attach the current activity at log time, even when the logger is cached. */
val Logger.wired: Logger
    get() = wire()

/** Add reusable fields to this logger. Later definitions of the same name win. */
fun Logger.wire(vararg properties: LogEventProperty): Logger {
    val logger = this as? PropertyLogger
    if (properties.isEmpty()) {
        return logger ?: PropertyLogger(this)
    }

    // Extend the existing chain in declaration order so later definitions win.
    var head = logger?.lastProperty ?: Zombie
    for (property in properties) {
        head = when (head) {
            Zombie -> property
            else -> head + property
        }
    }
    return PropertyLogger(logger?.delegate ?: this, head)
}

// Require one pair so that wire() remains unambiguous.
fun Logger.wire(first: Pair<String, Any?>, vararg rest: Pair<String, Any?>): Logger {
    var properties = LogEventProperty(first)
    for (field in rest) {
        properties += LogEventProperty(field)
    }
    return wire(properties)
}
