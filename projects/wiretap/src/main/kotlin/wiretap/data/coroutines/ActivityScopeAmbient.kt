package wiretap.data.coroutines

import wiretap.data.ActivityScope

object ActivityScopeAmbient {
    private val storage = ThreadLocal<ActivityScope?>()

    val current: ActivityScope?
        get() = storage.get()

    fun push(activity: ActivityScope): AutoCloseable {
        val previous = current
        storage.set(activity)

        // Restore whatever was on this thread before this particular push.
        return AutoCloseable {
            check(current === activity) { "Close activities on the opening thread in reverse order." }
            if (previous == null) {
                storage.remove()
            } else {
                storage.set(previous)
            }
        }
    }
}
