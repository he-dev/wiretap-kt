package wiretap.data

import kotlin.test.*

class IntelTest {
    @Test
    fun countsEachSampleOnlyOnce() {
        val intel = Intel()
        val sample = intel.measure()

        sample.close()
        sample.close()

        assertEquals(1L, intel.total.count)
    }

    @Test
    fun returnsTheResultOfTheMeasuredBlock() {
        val intel = Intel()

        assertEquals(42, intel.measure { 42 })
    }

    @Test
    fun recordsTheSampleEvenWhenTheMeasuredBlockThrows() {
        val intel = Intel()

        assertFailsWith<IllegalArgumentException> {
            intel.measure {
                countAs("fail")
                require(false)
            }
        }

        assertEquals(1L, intel.total.count)
        assertEquals(1L, intel["fail"].count)
    }

    @Test
    fun groupsLabelsIgnoringCase() {
        val intel = Intel()

        intel.measure { countAs("okay") }
        intel.measure { countAs("OKAY") }

        assertEquals(2L, intel["okay"].count)
    }

    @Test
    fun rejectsReclassificationOfAnExistingSample() {
        val intel = Intel()

        intel.measure {
            countAs("okay")
            assertFailsWith<IllegalStateException> { countAs("fail") }
        }
    }

    @Test
    fun rejectsClassificationOfAClosedSample() {
        val sample = Intel().measure()
        sample.close()

        assertFailsWith<IllegalStateException> { sample.countAs("late") }
    }

    @Test
    fun throwsWhenLookingUpAnUnknownLabel() {
        val intel = Intel()

        assertFailsWith<NoSuchElementException> { intel["unknown"] }
    }

    @Test
    fun preservesPreviouslyRetrievedStatistics() {
        val intel = Intel()
        intel.countItem("okay", 10.0)
        val previousTotal = intel.total
        val previousLabel = intel["okay"]

        intel.countItem("okay", 20.0)

        assertEquals(1L, previousTotal.count)
        assertEquals(1L, previousLabel.count)
    }

    @Test
    fun calculatesRatiosRelativeToTheTotalOrAnotherLabel() {
        val intel = Intel()
        intel.countItem("okay", 10.0)
        intel.countItem("okay", 20.0)
        intel.countItem("fail", 30.0)
        intel.countItem(null, 40.0)

        assertEquals(4L, intel.total.count)
        assertEquals(0.5, intel.ratio("okay"))
        assertEquals(2.0, intel.ratio("OKAY", "fail"))
    }
}
