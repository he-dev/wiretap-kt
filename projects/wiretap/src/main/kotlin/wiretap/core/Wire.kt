package wiretap.core

import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
import wiretap.data.LogEventPropertyValue
import wiretap.data.Exceptions

/** Creates a reference to an earlier defined [LogEventProperty]. */
fun wire(name: String) = wire(name) {
    val property = properties[name]
    if (property == null || property is LogEventPropertyValue.Missing) {
        throw Exceptions(name)
    }
    property.raw
}

/** Creates a [LogEventProperty] with a constant value. */
fun wire(field: Pair<String, Any?>) = LogEventProperty(field.first, getValue = { field.second })

/** Creates a lazy [LogEventProperty] whose value is computed on demand. */
fun wire(name: String, getValue: LogEventContext.() -> Any?) =
    LogEventProperty(name, getValue = getValue)


