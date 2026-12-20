package wiretap.slf4j.core

import org.slf4j.Logger
import wiretap.slf4j.util.WiredLogger

/** Enables Wiretap on this logger. */
val Logger.wired: WiredLogger
    get() = this as? WiredLogger ?: WiredLogger(this)

