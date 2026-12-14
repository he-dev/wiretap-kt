package wiretap.data

import java.util.Collections
import wiretap.core.ActivityScope

/** One enabled logging call. Suppliers see only fields resolved so far. */
class LogEventContext(
    val activity: ActivityScope? = ActivityScope.current(),
    properties: Map<String, Any?> = emptyMap(),
) {
    // A live view lets later arguments read earlier fields without copying the map.
    val properties: Map<String, Any?> = Collections.unmodifiableMap(properties)
    val depth: Int? get() = activity?.depth
    val path: List<String>? get() = activity?.path

    // Each event takes its own reading on first use, shared by all its suppliers.
    val elapsedMs: Long? by lazy(LazyThreadSafetyMode.NONE) { activity?.elapsedMs }
}
