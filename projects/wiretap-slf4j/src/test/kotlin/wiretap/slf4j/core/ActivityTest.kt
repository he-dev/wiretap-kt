package wiretap.slf4j.core

import kotlin.test.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import wiretap.core.*
import wiretap.data.*
import wiretap.slf4j.RecordingLogger
import wiretap.slf4j.fields

class ActivityTest {
    private val native = RecordingLogger()
    private val logger = native.wired
    private val events = native.events

    @Test
    fun preservesEventCodesAndCustomToastsAndBranches() {
        beginActivity("AsCron", Baseline).use {
            logger.init.info("start")
            logger.info("progress")
            logger.veto.wire(ActivityToast("disabled"), ActivityBranch("WhenDisabled")).info("skip")
            logger.halt.info("stop")
            logger.fail.warn("failed")
            logger.okay.info("done")
        }

        val fields = events.map { it.fields }
        assertTrue(fields.all { it["activity.about"] == "AsCron" && it["activity.story"] == "baseline" })
        assertEquals(listOf("init", null, "veto", "halt", "fail", "okay"), fields.map { it["activity.event"] })
        assertEquals("disabled", fields[2]["activity.toast"])
        assertEquals("WhenDisabled", fields[2]["activity.branch"])
        assertTrue(fields.filterNot { it["activity.event"] == "veto" }.all {
            "activity.toast" !in it && "activity.branch" !in it
        })
    }

    @Test
    fun marksEndedEventsWithStatusAndDuration() {
        for ((ending, code) in listOf(Veto to "veto", Halt to "halt", Fail to "fail", Okay to "okay")) {
            beginActivity("import").use {
                logger.init.info("Starting")
                logger.wire(ending).info("Finished")
            }
            val record = events.last().fields
            assertEquals(code, record["activity.event"])
            assertEquals("ended", record["activity.status"])
            assertTrue(assertIs<Long>(record["activity.duration_ms"]) >= 0)
            assertFalse("activity.elapsed_ms" in record)
        }
    }

    @Test
    fun selectsDurationByStatusIndependentlyOfTheEventCode() {
        beginActivity("import").use {
            logger.init.info("Starting")
            logger.wire(ActivityEvent("okay"), ActivityStatus("in-progress")).info("Step succeeded")
            logger.wire(ActivityEvent("cancelled"), Ended).info("Cancelled")
        }

        val (started, progress, cancelled) = events.map { it.fields }
        assertEquals("init", started["activity.event"])
        assertFalse("activity.status" in started)
        val elapsed = assertIs<Long>(progress["activity.elapsed_ms"])
        assertTrue(elapsed >= 0)
        assertFalse("activity.duration_ms" in progress)
        assertTrue(assertIs<Long>(cancelled["activity.duration_ms"]) >= elapsed)
        assertFalse("activity.elapsed_ms" in cancelled)
    }

    @Test
    fun resolvesCachedLoggerPropertiesInTheCurrentActivity() = runBlocking {
        val cached = withActivity("import", Baseline, wire("file" to "a")) {
            val cached = native.wired
            cached.info("{}", wire("file"))
            withActivity("validate", wire("file" to "b")) {
                withContext(Dispatchers.Default) {
                    cached.info("{}", wire("file"))
                    cached.wire(Internal).atInfo().addArgument(wire("file")).log("{}")
                }
            }
            cached.info("{}", wire("file"))
            cached
        }
        cached.info("Outside")

        val fields = events.map { it.fields }
        assertEquals(listOf("import", "validate", "validate", "import", null), fields.map { it["activity.about"] })
        assertEquals(listOf("baseline", "baseline", "internal", "baseline", null), fields.map { it["activity.story"] })
        assertEquals(listOf("a", "b", "b", "a"), events.take(4).map { it.arguments.single() })
        assertEquals(fields[0].getValue("trace.span_id"), fields[1].getValue("trace.parent_id"))
        assertTrue(fields.last().isEmpty())
    }

    @Test
    fun reportsElapsedTimeAndFormatsExplicitDuration() {
        beginActivity("import").use {
            logger.info("Reading")
            logger.okay.info("{} {}", Activity.DurationMs.withFormat("%06d"), Activity.DurationMs)
        }
        assertIs<Long>(events.first().fields["activity.elapsed_ms"])
        val event = events.last()
        val ms = assertIs<Long>(event.fields["activity.duration_ms"])
        assertEquals(listOf(ms.toString().padStart(6, '0'), ms.toString()), event.arguments)
        assertFalse("activity.elapsed_ms" in event.fields)
    }
}
