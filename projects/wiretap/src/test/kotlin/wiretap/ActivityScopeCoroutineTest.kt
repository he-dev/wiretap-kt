package wiretap

import java.util.concurrent.Executors
import kotlin.test.*
import kotlinx.coroutines.*
import wiretap.core.ActivityScope
import wiretap.core.beginActivity
import wiretap.core.withActivity
import wiretap.data.Benchmark

class ActivityScopeCoroutineTest {
    @Test
    fun eachResumeOwnsItsPop() = runBlocking {
        withActivity("outer") { outer ->
            outer.close()
            assertSame(outer, ActivityScope.current())
            withContext(Dispatchers.Default) {
                beginActivity("inner").use { inner ->
                    assertSame(inner, ActivityScope.current())
                }
                assertSame(outer, ActivityScope.current())
            }
            assertSame(outer, ActivityScope.current())
        }
        assertNull(ActivityScope.current())
    }

    @Test
    fun siblingsAndDispatcherReuse() = runBlocking {
        val stats = Benchmark()
        Executors.newSingleThreadExecutor().asCoroutineDispatcher().use { worker ->
            val total = withActivity("outer") { outer ->
                (1..32).map { index ->
                    async(worker) {
                        assertSame(outer, ActivityScope.current())
                        withActivity("child-$index") { child ->
                            assertSame(outer, child.parent)
                            stats.measure {
                                countAs("child")
                                yield()
                                assertSame(child, ActivityScope.current())
                                withContext(Dispatchers.Default) {
                                    delay(1)
                                    assertSame(child, ActivityScope.current())
                                }
                                index
                            }
                        }.also { assertSame(outer, ActivityScope.current()) }
                    }
                }.awaitAll().sum()
            }
            assertEquals(528, total)
            assertEquals(32L, stats["child"].count)
            assertNull(withContext(worker) { ActivityScope.current() })
        }
        assertNull(ActivityScope.current())
    }

    @Test
    fun cancellationAndFailure() = runBlocking {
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
