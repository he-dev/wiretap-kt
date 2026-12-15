package wiretap.core

import org.slf4j.Logger
import wiretap.data.First
import wiretap.data.Last
import wiretap.data.Okay


val Logger.last: Logger
    get() = wire(Last)

val Logger.okay: Logger
    get() = wire(Okay)

val Logger.first: Logger
    get() = wire(First)

