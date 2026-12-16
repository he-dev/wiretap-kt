package wiretap.logback.util

import ch.qos.logback.classic.spi.ILoggingEvent
import net.logstash.logback.composite.AbstractJsonProvider
import tools.jackson.core.JsonGenerator

/**
 * Writes dotted property names as nested JSON objects.
 * Requires each name to identify either a value or a group of properties.
 */
class PrettyJsonProvider : AbstractJsonProvider<ILoggingEvent>() {
    // Distinguishes objects created here from maps supplied as property values.
    private class PropertyTree : LinkedHashMap<String, Any?>()

    override fun writeTo(generator: JsonGenerator, event: ILoggingEvent) {
        val properties = PropertyTree()

        for (pair in event.keyValuePairs.orEmpty()) {
            val path = pair.key.split('.')
            var current = properties

            for (name in path.dropLast(1)) {
                current = current.getOrPut(name) { PropertyTree() } as PropertyTree
            }

            current[path.last()] = pair.value
        }

        for ((name, value) in properties) {
            generator.writePOJOProperty(name, value)
        }
    }
}
