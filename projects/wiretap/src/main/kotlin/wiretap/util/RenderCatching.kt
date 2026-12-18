package wiretap.util

import java.util.Locale
import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
import wiretap.data.LogEventPropertyValue

fun LogEventProperty.renderCatching(
    context: LogEventContext,
    onError: (String, Exception) -> Unit,
): Pair<String, LogEventPropertyValue> {
    val raw = try {
        getValue(context)
    } catch (error: Exception) {
        onError(name, error)
        return name to LogEventPropertyValue.Invalid(name, null, error)
    }

    if (raw == null) {
        return name to LogEventPropertyValue.Missing(name)
    }

    val formatted = try {
        when (val format = format) {
            null -> raw.toString()
            else -> String.format(Locale.ROOT, format, raw)
        }
    } catch (error: Exception) {
        onError(name, error)
        return name to LogEventPropertyValue.Invalid(name, raw, error)
    }
    return name to LogEventPropertyValue.Rendered(raw, formatted)
}
