package wiretap.slf4j.core

import wiretap.data.Veto
import wiretap.data.Init
import wiretap.data.Tick
import wiretap.data.Halt
import wiretap.data.Fail
import wiretap.data.Okay

import wiretap.slf4j.util.WiredLogger

val WiredLogger.veto: WiredLogger
    get() = this + Veto

val WiredLogger.init: WiredLogger
    get() = this + Init

val WiredLogger.tick: WiredLogger
    get() = this + Tick

val WiredLogger.halt: WiredLogger
    get() = this + Halt

val WiredLogger.fail: WiredLogger
    get() = this + Fail

val WiredLogger.okay: WiredLogger
    get() = this + Okay
