package wiretap.slf4j.core

import org.slf4j.Logger
import wiretap.core.wire as property
import wiretap.data.LogEventProperty
import wiretap.slf4j.util.PropertyLogger

/** Enables Wiretap on this logger. */
val Logger.wired: PropertyLogger
    get() = this as? PropertyLogger ?: PropertyLogger(this)

/** Adds properties in declaration order. */
fun PropertyLogger.wire(
    first: LogEventProperty,
    vararg rest: LogEventProperty,
): PropertyLogger =
    rest.fold(this + first, PropertyLogger::plus)

/** Adds constant fields in declaration order. */
fun PropertyLogger.wire(
    first: Pair<String, Any?>,
    vararg rest: Pair<String, Any?>,
): PropertyLogger =
    rest.fold(this + property(first)) { logger, field ->
        logger + property(field)
    }
