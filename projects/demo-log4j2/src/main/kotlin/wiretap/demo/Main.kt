package wiretap.demo

import org.slf4j.LoggerFactory
import wiretap.core.wire
import wiretap.slf4j.core.wired
import wiretap.log4j2.core.rx
import wiretap.log4j2.core.use

private val logger = LoggerFactory.getLogger("wiretap.demo").wired

fun main() = demoLog4j2()

private fun demoLog4j2() {
    logger.rx.subscribe { event ->
        println("Outer [${event.loggerName}] ${event.message.formattedMessage}")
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
            // The Log4j2 SLF4J provider stores key-value pairs as strings.
            val number = event.contextData.getValue<String>("number")?.toIntOrNull()
            number != null && number % 2 == 0
        }
        .subscribe { event ->
            println("Inner [${event.loggerName}] ${event.message.formattedMessage}")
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
