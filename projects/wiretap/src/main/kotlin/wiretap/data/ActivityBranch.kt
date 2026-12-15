package wiretap.data

class ActivityBranch(val value: String) :
    LogEventProperty("activity.branch", getValue = { value })
