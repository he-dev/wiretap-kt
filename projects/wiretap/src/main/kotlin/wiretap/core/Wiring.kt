package wiretap.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.withContext
import wiretap.data.ActivityScope
import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
import wiretap.data.LogEventPropertyNotFound
import wiretap.data.coroutines.ActivityScopeAmbient
import wiretap.data.coroutines.ActivityScopeContextElement

/**
 * Begins a new [ActivityScope] [about] the specified operation.
 */
fun beginActivity(
    about: String,
    vararg state: LogEventProperty,
    traceId: String? = null,
    parentId: String? = null,
) = ActivityScope(
    about,
    state.reduceOrNull(LogEventProperty::plus),
    traceId = traceId,
    parentId = parentId,
    pop = ActivityScopeAmbient::push,
)

/** Begins a new suspended [ActivityScope] [about] the specified operation. */
suspend fun <R> withActivity(
    about: String,
    vararg state: LogEventProperty,
    traceId: String? = null,
    parentId: String? = null,
    block: suspend CoroutineScope.(ActivityScope) -> R,
): R {
    val chain = state.reduceOrNull(LogEventProperty::plus)
    val activity = ActivityScope(about, chain, traceId = traceId, parentId = parentId)
    return withContext(ActivityScopeContextElement(activity)) { block(activity) }
}

/** Creates a reference to a property of the current event. */
fun wire(name: String) = wire(name) {
    val value = properties[name] ?: throw LogEventPropertyNotFound(name)
    // A formatting error leaves the raw value usable with another format.
    if (value.raw == null && value.error != null) {
        throw value.error
    }
    value.raw
}

/** Creates a property with a constant value. */
fun wire(field: Pair<String, Any?>) = LogEventProperty(field.first, getValue = { field.second })

/** Creates a property whose value is computed when an enabled statement needs it. */
fun wire(name: String, getValue: LogEventContext.() -> Any?) =
    LogEventProperty(name, getValue = getValue)


