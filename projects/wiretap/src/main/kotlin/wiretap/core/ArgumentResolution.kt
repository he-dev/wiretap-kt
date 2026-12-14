package wiretap.core

import java.util.IllegalFormatException
import java.util.Locale
import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
import wiretap.util.get

// core: Evaluates a [LogEventProperty] is a non-throwing manner.
fun LogEventContext.evaluate(property: LogEventProperty, warn: (String) -> Unit): Any? = try {
    property.getValue?.invoke(this)
} catch (error: Exception) {
    // A failed evaluation should not swallow errors.
    warn("Wiretap could not evaluate '${property.name}': ${error.message}")
    null
}

/**
 * Resolve one placeholder against fields already available on the event.
 * The first result goes to the message. The optional pair carries the raw field
 * for publication and for lookups by subsequent arguments.
 */
fun LogEventContext.resolve(
    argument: Any?,
    warn: (String) -> Unit = {},
): Pair<Any?, Pair<String, Any?>?> {
    if (argument !is LogEventProperty) {
        return argument to null
    }

    // A supplier returning null still wins over any value already in the context.
    val value = when (argument.getValue) {
        null -> properties[argument]
        else -> evaluate(argument, warn)
    }

    // Keep an explicitly wrapped exception out of the logger's trailing cause slot.
    val raw = when (value) {
        is Throwable -> value.toString()
        else -> value
    }
    // Formatting only affects the message. Even if it fails, keep the raw field.
    val formatted = when (raw) {
        null -> "{${argument.name}?}"
        else -> when (val format = argument.format) {
            null -> raw
            else -> try {
                String.format(Locale.ROOT, format, raw)
            } catch (error: IllegalFormatException) {
                warn("Wiretap could not format '${argument.name}' with '$format': ${error.message}")
                "{${argument.name}!}"
            }
        }
    }
    val property = if (argument.getValue == null) {
        null
    } else {
        argument.name to raw
    }
    return formatted to property
}
