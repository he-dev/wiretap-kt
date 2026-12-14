package wiretap.slf4j

import org.slf4j.Logger
import wiretap.data.First
import wiretap.data.Last
import wiretap.data.LogEventProperty
import wiretap.data.LogEventProperty.Companion.Zombie
import wiretap.data.Okay

/** Attach the current activity at log time, even when the logger is cached. */
val Logger.wired: Logger
    get() = wire()

val Logger.last: Logger
    get() = wire(Last)

val Logger.okay: Logger
    get() = wire(Okay)

val Logger.first: Logger
    get() = wire(First)

/** Add reusable fields to this logger. Later definitions of the same name win. */
fun Logger.wire(vararg properties: LogEventProperty): Logger {
    val logger = this as? PropertyLogger
    if (properties.isEmpty()) {
        return logger ?: PropertyLogger(this)
    }

    var head = logger?.lastProperty ?: Zombie
    for (property in properties) {
        head += property
    }
    return PropertyLogger(logger?.delegate ?: this, head)
}

// Require one pair so that wire() remains unambiguous.
fun Logger.wire(first: Pair<String, Any?>, vararg rest: Pair<String, Any?>): Logger =
    wire(LogEventProperty(first), *Array(rest.size) { LogEventProperty(rest[it]) })
