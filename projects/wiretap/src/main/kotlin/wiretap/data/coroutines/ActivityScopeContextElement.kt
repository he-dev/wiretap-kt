package wiretap.data.coroutines

import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.ThreadContextElement
import wiretap.core.ActivityScope

/** Install the captured activity on resume and restore the thread’s previous activity on suspension. */
internal class ActivityScopeContextElement(
    private val activity: ActivityScope,
) : ThreadContextElement<AutoCloseable> {

    override val key: CoroutineContext.Key<ActivityScopeContextElement>
        get() = Key

    override fun updateThreadContext(context: CoroutineContext): AutoCloseable =
        ActivityScopeAmbient.push(activity)

    override fun restoreThreadContext(
        context: CoroutineContext,
        oldState: AutoCloseable,
    ) {
        oldState.close()
    }

    companion object Key : CoroutineContext.Key<ActivityScopeContextElement>
}
