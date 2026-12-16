package wiretap.data

/** Allows to attach code-like information about why certain event occurred. */
class ActivityToast(val value: String) :
    LogEventProperty("activity.toast", getValue = { value })
