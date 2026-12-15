package wiretap.data

class ActivityToast(val value: String) :
    LogEventProperty("activity.toast", getValue = { value })
