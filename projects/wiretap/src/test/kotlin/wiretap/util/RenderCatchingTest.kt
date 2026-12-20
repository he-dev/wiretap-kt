package wiretap.util

import java.util.IllegalFormatConversionException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.fail
import wiretap.core.wire
import wiretap.data.LogEventContext
import wiretap.data.LogEventPropertyValue

class RenderCatchingTest {
    @Test
    fun rendersTheFormattedValueAlongsideTheRawValue() {
        val property = wire("rows" to 42).withFormat("%04d")
        val (_, value) = property.renderCatching(LogEventContext()) { _, error -> fail("Unexpected error", error) }

        assertEquals(LogEventPropertyValue.Rendered(42, "0042"), value)
    }

    @Test
    fun returnsMissingWithoutReportingAnErrorForAnUnknownProperty() {
        val (_, value) = wire("rows").renderCatching(LogEventContext()) { _, error -> fail("Unexpected error", error) }

        assertIs<LogEventPropertyValue.Missing>(value)
        assertEquals("{rows?}", value.formatted)
    }

    @Test
    fun rendersNullReturnedByASupplier() {
        val property = wire("middle_name") { null }
        val (_, value) = property.renderCatching(LogEventContext()) { _, error -> fail("Unexpected error", error) }

        assertEquals(LogEventPropertyValue.Rendered(null, "null"), value)
    }

    @Test
    fun reportsNoSuchElementExceptionFromASupplierAsAnEvaluationError() {
        val property = wire("customer") { emptyList<String>().first() }
        val errors = mutableListOf<Exception>()
        val (_, value) = property.renderCatching(LogEventContext()) { _, error -> errors += error }

        assertIs<LogEventPropertyValue.EvaluationError>(value)
        assertIs<NoSuchElementException>(value.error)
        assertSame(value.error, errors.single())
    }

    @Test
    fun reportsSupplierFailuresOnceAndRetainsTheException() {
        val failure = NumberFormatException("invalid id")
        val property = wire("customer.id") { throw failure }
        val errors = mutableListOf<Pair<String, Exception>>()
        val (_, value) = property.renderCatching(LogEventContext()) { name, error -> errors += name to error }

        assertEquals(LogEventPropertyValue.EvaluationError("customer.id", failure), value)
        assertEquals("{customer.id!NumberFormatException}", value.formatted)
        val (name, error) = errors.single()
        assertEquals("customer.id", name)
        assertSame(failure, error)
    }

    @Test
    fun preservesRawValueWhenFormattingFails() {
        val property = wire("amount" to 123.456).withFormat("%d")
        val errors = mutableListOf<Pair<String, Exception>>()
        val (_, value) = property.renderCatching(LogEventContext()) { name, error -> errors += name to error }

        assertIs<LogEventPropertyValue.FormattingError>(value)
        assertEquals(123.456, value.raw)
        assertEquals("{amount:IllegalFormatConversionException}", value.formatted)
        assertIs<IllegalFormatConversionException>(value.error)
        val (name, error) = errors.single()
        assertEquals("amount", name)
        assertSame(value.error, error)
    }
}
