package wiretap.data

import wiretap.core.wire

/** Identifiers of the current trace and span. */
object Trace {
    val Id = wire("trace.id")
    val SpanId = wire("trace.span_id")
    val ParentId = wire("trace.parent_id")
}
