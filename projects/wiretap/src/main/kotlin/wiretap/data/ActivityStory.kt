package wiretap.data

class ActivityStory(val value: String) :
    LogEventProperty("activity.story", getValue = { value })

val Baseline = ActivityStory("baseline")
val Internal = ActivityStory("internal")
val Metadata = ActivityStory("metadata")
val Stranger = ActivityStory("stranger")
