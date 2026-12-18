package wiretap.demo

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import wiretap.core.beginActivity
import wiretap.core.wire
import wiretap.core.withActivity
import wiretap.data.Activity
import wiretap.data.Baseline
import wiretap.slf4j.core.init
import wiretap.slf4j.core.okay
import wiretap.slf4j.core.veto
import wiretap.slf4j.core.wired
import wiretap.logback.core.propertyOrNull
import wiretap.logback.core.rx
import wiretap.logback.core.use
import wiretap.logback.data.IntelObserver

private const val LOGGER_NAME = "wiretap.demo"
private val logger = LoggerFactory.getLogger(LOGGER_NAME).wired

fun main() = runBlocking {
    demoBasics()
    demoSubscriptions()
    demoIntel()
}

private suspend fun demoBasics() {
    beginActivity("invoice").use {
        logger.info("Invoice total: {} EUR.", wire("amount" to 123.456).withFormat("%.2f"))
    }
    logger.info("Processing customer {}.", wire("customer.name"))

    withActivity("import", Baseline, wire("file" to "customers.csv")) {
        logger.init.info("Reading {}.", wire("file"))

        withActivity("validate") {
            logger.info("Checking {} at depth {}.", Activity.Path, Activity.Depth)
            logger.info("Current operation: {}.", wire("debug.breadcrumbs") {
                path?.joinToString(" > ")
            })
        }
        logger.info("Imported {} rows in {} ms.", wire("rows" to 42), Activity.DurationMs)

        logger.info("Average for {} rows: {} ms.", wire("rows" to 42), wire("average_ms") {
            val rows = this["rows"] as Int
            elapsedMs?.toDouble()?.div(rows)
        }.withFormat("%.2f"))

        logger.okay.info("Finished {} in {} ms.", Activity.About, Activity.DurationMs.withFormat("%04d"))
    }
}

private fun demoSubscriptions() {
    logger.rx.subscribe { event ->
        println("Outer [${event.loggerName}] ${event.formattedMessage}")
    }.use {
        logger.info("Starting import.")
        importRows()
        logger.info("Finished import.")
    }
    logger.info("Subscription closed.")
}

private fun importRows() {
    val subscription = logger.rx
        .filter { event ->
            val number = event.propertyOrNull<Int>("number")
            number != null && number % 2 == 0
        }
        .subscribe { event ->
            println("Inner [${event.loggerName}] ${event.formattedMessage}")
        }
    try {
        for (number in 1..10) {
            logger.info("Importing row {}.", wire("number" to number))
        }

        val row = ""
        require(row.isNotBlank()) { "Empty row" }
    } catch (error: IllegalArgumentException) {
        logger.warn("Skipping row. {}", error.message)
    } finally {
        subscription.dispose()
    }
}

private suspend fun demoIntel() {
    val intel = IntelObserver(LOGGER_NAME, "ImportFile")
    logger.rx.subscribe(intel).use {
        withActivity("ImportBatch") {
            for (filename in listOf("orders.csv", "notes.txt", "customers.csv")) {
                withActivity("ImportFile", wire("filename" to filename)) {
                    if (filename.endsWith(".csv")) {
                        logger.init.info("Importing {}.", wire("filename"))
                        delay(10)
                        logger.okay.info("Imported {}.", wire("filename"))
                    } else {
                        logger.veto.info("Skipping {}.", wire("filename"))
                    }
                }
            }
            logger.okay.info("Batch complete.")
        }
    }

    println(
        "Files: ${intel.total.count}, imported: ${intel["okay"].count}, " +
            "skipped: ${intel["veto"].count}, mean: ${"%.2f".format(intel.total.meanMs)} ms"
    )
}
