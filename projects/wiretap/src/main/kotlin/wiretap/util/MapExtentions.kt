package wiretap.util

import wiretap.data.LogEventProperty

// Only the name identifies a field in the event. Looking it up never runs the supplier.
operator fun Map<String, Any?>.contains(property: LogEventProperty): Boolean =
    property.name in this

operator fun Map<String, Any?>.get(property: LogEventProperty): Any? =
    this[property.name]

operator fun MutableMap<String, Any?>.set(property: LogEventProperty, value: Any?) {
    this[property.name] = value
}
