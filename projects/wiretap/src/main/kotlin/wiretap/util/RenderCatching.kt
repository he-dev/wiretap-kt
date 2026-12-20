package wiretap.util

import java.util.Locale
import wiretap.data.LogEventContext
import wiretap.data.LogEventProperty
import wiretap.data.LogEventPropertyValue
import wiretap.data.Exceptions

/** Renders null values, marks missing references silently and reports evaluation or formatting failures to [onError]. */
fun LogEventProperty.renderCatching(
    context: LogEventContext,
    onError: (String, Exception) -> Unit,
): Pair<String, LogEventPropertyValue> {
    val raw = try {
        getValue(context)
    } catch (_: Exceptions) {
        return name to LogEventPropertyValue.Missing(name)
    } catch (error: Exception) {
        onError(name, error)
        return name to LogEventPropertyValue.EvaluationError(name, error)
    }

    val formatted = try {
        when (val format = format) {
            null -> raw.toString()
            else -> String.format(Locale.ROOT, format, raw)
        }
    } catch (error: Exception) {
        onError(name, error)
        return name to LogEventPropertyValue.FormattingError(name, raw, error)
    }

    return name to LogEventPropertyValue.Rendered(raw, formatted)
}
