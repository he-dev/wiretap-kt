package wiretap.data

class ActivityEvent(val value: String) :
    LogEventProperty("activity.event", getValue = { value })

val Veto = Activity.Final + ActivityEvent("veto")
val Init = ActivityEvent("init")
val Halt = Activity.Final + ActivityEvent("halt")
val Fail = Activity.Final + ActivityEvent("fail")
val Okay = Activity.Final + ActivityEvent("okay")
