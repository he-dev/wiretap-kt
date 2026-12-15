package wiretap.slf4j.core

import org.slf4j.Logger
import wiretap.data.Fail
import wiretap.data.Halt
import wiretap.data.Init
import wiretap.data.Okay
import wiretap.data.Veto

val Logger.veto: Logger
    get() = wire(Veto)

val Logger.init: Logger
    get() = wire(Init)

val Logger.halt: Logger
    get() = wire(Halt)

val Logger.fail: Logger
    get() = wire(Fail)

val Logger.okay: Logger
    get() = wire(Okay)
