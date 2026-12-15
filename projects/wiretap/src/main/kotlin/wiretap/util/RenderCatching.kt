package wiretap.util

import java.util.Locale
import wiretap.data.LogEventPropertyNotFound
import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
import wiretap.data.LogEventPropertyValue

fun LogEventProperty.renderCatching(context: LogEventContext): Pair<String, LogEventPropertyValue> {
    val raw = try {
        getValue(context)
    } catch (error: LogEventPropertyNotFound) {
        return name to LogEventPropertyValue.missing(name)
    } catch (error: Exception) {
        return name to LogEventPropertyValue.invalid(name, null, error)
    }

    if (raw == null) {
        return name to LogEventPropertyValue.missing(name)
    }

    val formatted = try {
        when (val format = format) {
            null -> raw.toString()
            else -> String.format(Locale.ROOT, format, raw)
        }
    } catch (error: Exception) {
        return name to LogEventPropertyValue.invalid(name, raw, error)
    }
    return name to LogEventPropertyValue(raw, formatted)
}
