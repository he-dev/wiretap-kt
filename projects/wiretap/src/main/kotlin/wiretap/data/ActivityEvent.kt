package wiretap.data

class ActivityEvent(val value: String) :
    LogEventProperty("activity.event", getValue = { value })

val Veto = ActivityEvent("veto") + Ended
val Init = ActivityEvent("init")
val Tick = ActivityEvent("tick")
val Halt = ActivityEvent("halt") + Ended
val Fail = ActivityEvent("fail") + Ended
val Okay = ActivityEvent("okay") + Ended
