package wiretap.util

import java.util.IllegalFormatConversionException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import wiretap.core.wire
import wiretap.data.LogEventContext

class RenderCatchingTest {
    @Test
    fun preservesRawValueWhenFormattingFails() {
        val property = wire("amount" to 123.456).withFormat("%d")
        val (_, value) = property.renderCatching(LogEventContext())

        assertEquals(123.456, value.raw)
        assertEquals("{amount!}", value.formatted)
        assertIs<IllegalFormatConversionException>(value.error)
    }
}
