package wiretap.data

/** Attaches a code that indicates why an activity event occurred. */
class ActivityToast(val value: String) :
    LogEventProperty("activity.toast", getValue = { value })
