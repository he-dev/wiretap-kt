package wiretap

import java.util.concurrent.Executors
import kotlin.test.*
import kotlinx.coroutines.*
import wiretap.core.withActivity
import wiretap.data.ActivityScope

class CoroutineTest {
    @Test
    fun isolatesSiblingActivitiesAcrossDispatcherSwitches() = runBlocking {
        Executors.newSingleThreadExecutor().asCoroutineDispatcher().use { worker ->
            withActivity("outer") { outer ->
                (1..8).map { index ->
                    async(worker) {
                        withActivity("child-$index") { child ->
                            assertSame(outer, child.parent)
                            yield()
                            assertSame(child, ActivityScope.current())
                            withContext(Dispatchers.Default) {
                                assertSame(child, ActivityScope.current())
                            }
                        }
                        assertSame(outer, ActivityScope.current())
                    }
                }.awaitAll()
            }
            assertNull(withContext(worker) { ActivityScope.current() })
        }
        assertNull(ActivityScope.current())
    }

    @Test
    fun restoresTheParentScopeAfterCancellationOrFailure() = runBlocking {
        withActivity("outer") { outer ->
            val job = launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    withActivity("inner") { awaitCancellation() }
                } finally {
                    assertSame(outer, ActivityScope.current())
                }
            }
            job.cancelAndJoin()
            assertFailsWith<IllegalArgumentException> {
                withActivity("failed") { yield(); require(false) }
            }
            assertSame(outer, ActivityScope.current())
        }
        assertNull(ActivityScope.current())
    }
}
