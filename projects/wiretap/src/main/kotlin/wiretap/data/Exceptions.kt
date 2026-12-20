package wiretap.data

/** Signals that a property reference could not be resolved in the current event. */
internal class Exceptions(name: String) :
    NoSuchElementException("No log event property named '$name'.")
