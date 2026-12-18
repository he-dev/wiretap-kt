package wiretap.slf4j.core

import wiretap.data.Veto
import wiretap.data.Init
import wiretap.data.Halt
import wiretap.data.Fail
import wiretap.data.Okay

import wiretap.slf4j.util.PropertyLogger

val PropertyLogger.veto: PropertyLogger
    get() = this + Veto

val PropertyLogger.init: PropertyLogger
    get() = this + Init

val PropertyLogger.halt: PropertyLogger
    get() = this + Halt

val PropertyLogger.fail: PropertyLogger
    get() = this + Fail

val PropertyLogger.okay: PropertyLogger
    get() = this + Okay
