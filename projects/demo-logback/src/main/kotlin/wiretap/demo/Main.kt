package wiretap.demo

import kotlinx.coroutines.runBlocking

fun main() = runBlocking {
    Demo.showsActivityScopes()
    Demo.showsActivityCoroutines()
    Demo.showsActivityEvents()
    Demo.showsCustomProperties()
    Demo.showsLogEventBuffer()
    Demo.showsActivityIntel()
}
