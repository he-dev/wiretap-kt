package wiretap.data

import wiretap.core.wire
import kotlin.time.TimeSource
import wiretap.data.LogEventProperty.Companion.Zombie
import wiretap.data.coroutines.ActivityScopeAmbient

/** A timed operation with its own span and an immutable chain of inherited properties. */
class ActivityScope internal constructor(
    val about: String,
    state: LogEventProperty = Zombie,
    val parent: ActivityScope? = current(),
    traceId: String? = null,
    parentId: String? = null,
    pop: ((ActivityScope) -> AutoCloseable)? = null,
) : AutoCloseable {
    init {
        require(about.isNotBlank())
    }

    val depth: Int = (parent?.depth ?: -1) + 1

    // Sibling coroutines share this scope. Build the path once, only when requested.
    val path: List<String> by lazy {
        buildList {
            var scope: ActivityScope? = this@ActivityScope
            while (scope != null) {
                add(scope.about)
                scope = scope.parent
            }
            reverse()
        }
    }

    val trace: TraceW3C = TraceW3C.create(
        traceId ?: parent?.trace?.id,
        parentId ?: if (traceId == null) {
            parent?.trace?.spanId
        } else {
            null
        },
    )

    /** Caller-supplied state is the only chain shared with child scopes. */
    val state: LogEventProperty = parent?.state?.plus(state) ?: state

    val properties: LogEventProperty =
        wire(Activity.About.name to about) +
        wire(Activity.Depth.name to depth) +
        wire(Trace.Id.name to trace.id) +
        wire(Trace.SpanId.name to trace.spanId) +
        wire(Trace.ParentId.name to trace.parentId)

    private val start = TimeSource.Monotonic.markNow()
    val elapsedMs: Long get() = start.elapsedNow().inWholeMilliseconds

    // Push only after initialization. For withActivity each coroutine resume owns its own pop.
    private var pop = pop?.invoke(this)

    override fun close() {
        this@ActivityScope.pop?.close()
        this@ActivityScope.pop = null
    }

    companion object {
        fun current(): ActivityScope? = ActivityScopeAmbient.current
    }
}
