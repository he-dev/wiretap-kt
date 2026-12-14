package wiretap.data

class ActivityToast(val value: String) :
    LogEventProperty("activity.toast", getValue = { value })

val Next = ActivityToast("next")
val Veto = ActivityToast("veto")
val Info = ActivityToast("info")
val Okay = ActivityToast("okay")
val Fail = ActivityToast("fail")
