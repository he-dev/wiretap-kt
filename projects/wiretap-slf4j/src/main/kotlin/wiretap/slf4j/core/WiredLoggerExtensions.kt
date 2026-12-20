package wiretap.slf4j.core

import wiretap.data.LogEventProperty
import wiretap.slf4j.util.WiredLogger
import wiretap.core.wire as property


/** Adds properties in declaration order. */
fun WiredLogger.wire(
    first: LogEventProperty,
    vararg rest: LogEventProperty,
): WiredLogger =
    rest.fold(this + first, WiredLogger::plus)

/** Adds constant fields in declaration order. */
fun WiredLogger.wire(
    first: Pair<String, Any?>,
    vararg rest: Pair<String, Any?>,
): WiredLogger =
    rest.fold(this + property(first)) { logger, field ->
        logger + property(field)
    }
