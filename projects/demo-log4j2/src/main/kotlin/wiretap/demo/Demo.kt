package wiretap.demo

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import wiretap.core.beginActivity
import wiretap.core.wire
import wiretap.core.withActivity
import wiretap.data.Activity
import wiretap.log4j2.core.rx
import wiretap.log4j2.core.use
import wiretap.slf4j.core.fail
import wiretap.slf4j.core.halt
import wiretap.slf4j.core.init
import wiretap.slf4j.core.okay
import wiretap.slf4j.core.tick
import wiretap.slf4j.core.veto
import wiretap.slf4j.core.wire
import wiretap.slf4j.core.wired

object Demo {
    private val logger = LoggerFactory.getLogger(Demo::class.java).wired

    fun showsActivityScopes() {
        println("\nActivity scopes")

        beginActivity("outer", wire("language" to "English")).use {
            logger.info("This message belongs to the '{}' activity.", Activity.About)

            beginActivity("inner").use {
                logger.info("The nested activity has the path {} and depth {}.", Activity.Path, Activity.Depth)
                logger.info("The nested activity inherits the language '{}' from its parent.", wire("language"))
            }

            logger.info("The nested scope has closed. The current activity is '{}' again.", Activity.About)
        }
    }

    suspend fun showsActivityCoroutines() {
        println("\nActivities in coroutines")

        withActivity("parent") {
            logger.info("The current activity before suspension is '{}'.", Activity.About)
            delay(10)
            logger.info("The current activity after suspension is '{}'.", Activity.About)

            coroutineScope {
                for (name in listOf("first", "second")) {
                    launch {
                        logger.info("The '{}' coroutine inherits the '{}' activity.", name, Activity.About)
                        withActivity(name) {
                            delay(10)
                            logger.info("The '{}' coroutine now has its own activity path {}.", name, Activity.Path)
                        }
                    }
                }
            }

            logger.info("Both coroutines have finished. The parent activity is still '{}'.", Activity.About)
        }
    }

    fun showsActivityEvents() {
        println("\nActivity events")

        beginActivity("completion").use {
            logger.init.info("The init event marks the start of the activity.")
            logger.tick.info("The first tick reports progress.")
            logger.tick.info("A second tick reports further progress in the same activity.")
            logger.okay.info("The okay event marks successful completion after {} ms.", Activity.DurationMs)
        }

        beginActivity("interruption").use {
            logger.init.info("This activity starts normally.")
            logger.halt.info("The halt event records an interruption after the activity began.")
        }

        beginActivity("failure").use {
            logger.fail.warn("The fail event records an unsuccessful outcome.")
        }

        beginActivity("rejection").use {
            logger.veto.info("The veto event records that the operation was prevented from starting.")
        }
    }

    fun showsCustomProperties() {
        println("\nCustom properties")

        val labelled = logger.wire("language" to "English")
        labelled.info("This message reads the language '{}' from a property attached to the logger.", wire("language"))

        logger.info(
            "The area computed from width {} and height {} is {} square units.",
            wire("width" to 12),
            wire("height" to 8),
            wire("area") {
                val width = this["width"] as Int
                val height = this["height"] as Int
                width * height
            }
        )

        logger.info(
            "The message rounds 123.456 to {}. The amount property retains its precision.",
            wire("amount" to 123.456).withFormat("%.2f")
        )
        logger.info("A question mark identifies a missing property {}.", wire("missing"))
    }

    fun showsSubscriptions() {
        println("\nLog event subscriptions")

        logger.rx.subscribe { event ->
            println("The outer subscription received '${event.message.formattedMessage}'")
        }.use {
            logger.info("Only the outer subscription is active.")

            logger.rx.filter { event ->
                // The Log4j2 SLF4J provider stores key-value pairs as strings.
                val number = event.contextData.getValue<String>("number")?.toIntOrNull()
                number != null && number % 2 == 0
            }.subscribe { event ->
                println("The even-number subscription received '${event.message.formattedMessage}'")
            }.use {
                for (number in 1..4) {
                    logger.info("This event has number {}.", wire("number" to number))
                }
            }

            logger.info("The inner subscription has closed. Only the outer subscription receives this message.")
        }
        logger.info("Both subscriptions have closed. This message appears only in the configured logs.")
    }
}
