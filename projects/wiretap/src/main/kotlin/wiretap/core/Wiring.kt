package wiretap.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.withContext
import wiretap.data.ActivityScope
import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
import wiretap.data.LogEventProperty.Companion.Zombie
import wiretap.data.LogEventPropertyNotFound
import wiretap.data.coroutines.ActivityScopeAmbient
import wiretap.data.coroutines.ActivityScopeContextElement

/**
 * Make this activity current immediately. Close it in finally or with Kotlin's use.
 * Stay on this thread and use [withActivity] instead if the block can suspend.
 */
fun beginActivity(
    about: String,
    vararg properties: LogEventProperty,
    traceId: String? = null,
    parentId: String? = null,
) = ActivityScope(
    about,
    properties.reduceOrNull(LogEventProperty::plus) ?: Zombie,
    traceId = traceId,
    parentId = parentId,
    push = ActivityScopeAmbient::push,
)

/** Run [block] in a child activity and restore the previous scope on return, failure or cancellation. */
suspend fun <R> withActivity(
    about: String,
    vararg properties: LogEventProperty,
    traceId: String? = null,
    parentId: String? = null,
    block: suspend CoroutineScope.(ActivityScope) -> R,
): R {
    val chain = properties.reduceOrNull(LogEventProperty::plus) ?: Zombie
    val activity = ActivityScope(about, chain, traceId = traceId, parentId = parentId)
    return withContext(ActivityScopeContextElement(activity)) { block(activity) }
}

/** Read [name] from the current event when the message is resolved. */
fun wire(name: String, format: String? = null) =
    wire(name, format) {
        val value = properties[name] ?: throw LogEventPropertyNotFound(name)
        // A formatting error leaves the raw value usable with another format.
        if (value.raw == null && value.error != null) {
            throw value.error
        }
        value.raw
    }

/** Publish the raw value and apply [format] only to its message placeholder. */
fun wire(field: Pair<String, Any?>, format: String? = null) =
    LogEventProperty(field, format)

/** Compute the field when an enabled statement needs it. */
fun wire(name: String, format: String? = null, getValue: LogEventContext.() -> Any?) =
    LogEventProperty(name, format, getValue)


