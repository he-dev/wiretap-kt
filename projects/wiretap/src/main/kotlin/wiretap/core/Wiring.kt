package wiretap.core

import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty

/** Creates a reference to a property of the current event. */
fun wire(name: String) = wire(name) { this[name] }

/** Creates a property with a constant value. */
fun wire(field: Pair<String, Any?>) = LogEventProperty(field.first, getValue = { field.second })

/** Creates a property whose value is computed when an enabled statement needs it. */
fun wire(name: String, getValue: LogEventContext.() -> Any?) =
    LogEventProperty(name, getValue = getValue)


