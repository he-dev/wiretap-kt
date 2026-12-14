package wiretap.demo

import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import wiretap.core.beginActivity
import wiretap.core.format
import wiretap.core.wire
import wiretap.core.withActivity
import wiretap.data.Activity
import wiretap.data.Baseline
import wiretap.slf4j.first
import wiretap.slf4j.last
import wiretap.slf4j.okay
import wiretap.slf4j.wired

private val logger = LoggerFactory.getLogger("wiretap.demo").wired

fun main() = runBlocking {
    beginActivity("invoice").use {
        logger.info("Invoice total: {} EUR.", wire("amount" to 123.456, format = "%.2f"))
    }
    logger.info("Processing customer {}.", wire("customer.name"))

    withActivity("import", Baseline, wire("file" to "customers.csv")) {
        logger.first.info("Reading {}.", wire("file"))

        withActivity("validate") {
            logger.info("Checking {} at depth {}.", Activity.Path, Activity.Depth)
            logger.info("Current operation: {}.", wire("debug.breadcrumbs") {
                path?.joinToString(" > ")
            })
        }
        logger.info("Imported {} rows in {} ms.", wire("rows" to 42), Activity.DurationMs)

        logger.info("Average for {} rows: {} ms.", wire("rows" to 42), wire("average_ms", format = "%.2f") {
            val rows = properties["rows"] as Int
            elapsedMs?.toDouble()?.div(rows)
        })

        logger.last.okay.info("Finished {} in {} ms.", Activity.About, Activity.DurationMs.format("%04d"))
    }
}
