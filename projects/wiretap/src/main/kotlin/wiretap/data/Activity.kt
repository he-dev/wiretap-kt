package wiretap.data

import wiretap.core.wire

/** Activity fields available to log statements and scope definitions. */
object Activity {
    val About = wire("activity.about")
    val Depth = wire("activity.depth")
    val Path = wire("activity.path") { path }
    val Event = wire("activity.event")
    val Final = wire("activity.final" to true)
    val Story = wire("activity.story")
    val Branch = wire("activity.branch")
    val Toast = wire("activity.toast")

    val DurationMs = wire("activity.duration_ms") { elapsedMs }
    val ElapsedMs = wire("activity.elapsed_ms") { elapsedMs }
}
