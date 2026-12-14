package wiretap.data

class ActivityEvent(val value: String) :
    LogEventProperty("activity.event", getValue = { value })

val First = ActivityEvent("first")
val LastEvent = ActivityEvent("last")
val Last = LastEvent + Activity.DurationMs
val Beep = ActivityEvent("beep")
val Tick = ActivityEvent("tick")
