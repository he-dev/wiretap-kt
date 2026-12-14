package wiretap.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.withContext
import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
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
    *properties,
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
    val activity = ActivityScope(about, *properties, traceId = traceId, parentId = parentId)
    return withContext(ActivityScopeContextElement(activity)) { block(activity) }
}

/** Read [name] from the current event when the message is resolved. */
fun wire(name: String, format: String? = null) =
    LogEventProperty(name, format)

/** Publish the raw value and apply [format] only to its message placeholder. */
fun wire(field: Pair<String, Any?>, format: String? = null) =
    LogEventProperty(field, format)

/** Compute the field when an enabled statement needs it. */
fun wire(name: String, format: String? = null, getValue: LogEventContext.() -> Any?) =
    LogEventProperty(name, format, getValue)

/** Change the message format while retaining the supplier and the linked properties. */
fun LogEventProperty.format(pattern: String) =
    LogEventProperty(name, pattern, getValue, previous)
