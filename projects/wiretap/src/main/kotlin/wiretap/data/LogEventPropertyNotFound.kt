package wiretap.data

/** A reference couldn't find its field. A field explicitly set to null is still present. */
class LogEventPropertyNotFound internal constructor(
    val propertyName: String,
) : NoSuchElementException("Property '$propertyName' was not found.")
