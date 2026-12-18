package wiretap.data

class ActivityStatus(val value: String) :
    LogEventProperty(Activity.Status.name, getValue = { value })

val Ended = ActivityStatus("ended")
