package wiretap.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.withContext
import wiretap.data.ActivityScope
import wiretap.data.LogEventProperty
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
