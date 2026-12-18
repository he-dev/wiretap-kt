package wiretap.logback.data

import kotlin.test.Test
import kotlin.test.assertEquals
import org.slf4j.LoggerFactory
import wiretap.core.beginActivity
import wiretap.logback.core.rx
import wiretap.logback.core.use
import wiretap.slf4j.core.init
import wiretap.slf4j.core.okay
import wiretap.slf4j.core.veto
import wiretap.slf4j.core.wired

class IntelObserverTest {
    @Test
    fun groupsEndedActivitiesByEventForTheSelectedLoggerAndActivity() {
        val logger = LoggerFactory.getLogger("import").wired
        val other = LoggerFactory.getLogger("import.other").wired
        val intel = IntelObserver("import", "ImportFile")

        logger.rx.subscribe(intel).use {
            beginActivity("ImportBatch").use {
                beginActivity("ImportFile").use {
                    logger.init.info("Importing orders.csv")
                    other.okay.info("Checked orders.csv")
                    logger.okay.info("Imported orders.csv")
                }
                beginActivity("ImportFile").use { logger.veto.info("Skipping notes.txt") }
                beginActivity("ImportFile").use { logger.okay.info("Imported customers.csv") }
                logger.okay.info("Batch complete")
            }
        }
        beginActivity("ImportFile").use { logger.okay.info("Imported after disposal") }

        assertEquals(3L, intel.total.count)
        assertEquals(2L, intel["okay"].count)
        assertEquals(1L, intel["veto"].count)
    }
}
