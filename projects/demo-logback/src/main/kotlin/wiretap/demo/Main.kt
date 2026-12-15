package wiretap.demo

import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import wiretap.core.beginActivity
import wiretap.core.wire
import wiretap.core.withActivity
import wiretap.data.Activity
import wiretap.data.Baseline
import wiretap.data.withFormat
import wiretap.slf4j.core.init
import wiretap.slf4j.core.okay
import wiretap.slf4j.core.wired
import wiretap.logback.core.propertyOrDefault
import wiretap.logback.core.rx
import wiretap.logback.core.use

private val logger = LoggerFactory.getLogger("wiretap.demo").wired

fun main() = runBlocking {
    demoLogback()

    beginActivity("invoice").use {
        logger.info("Invoice total: {} EUR.", wire("amount" to 123.456, format = "%.2f"))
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

        logger.info("Average for {} rows: {} ms.", wire("rows" to 42), wire("average_ms", format = "%.2f") {
            val rows = this["rows"] as Int
            elapsedMs?.toDouble()?.div(rows)
        })

        logger.okay.info("Finished {} in {} ms.", Activity.About, Activity.DurationMs.withFormat("%04d"))
    }
}

private fun demoLogback() {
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
            val number = event.propertyOrDefault<Int>("number")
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
