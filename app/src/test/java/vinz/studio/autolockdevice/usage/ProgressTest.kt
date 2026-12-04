package vinz.studio.autolockdevice.usage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressTest {
    private val h = 3_600_000L
    private val goal = 3 * h

    @Test
    fun streakCountsBackFromYesterdayUntilOverGoalOrMissingDay() {
        val totals = mapOf(
            "2026-11-28" to 1 * h, // before the gap: not reachable
            "2026-11-30" to 5 * h, // over goal: stops here
            "2026-12-01" to 2 * h,
            "2026-12-02" to 3 * h, // exactly the goal counts
            "2026-12-03" to 1 * h,
        )
        assertEquals(3, Progress.streak(totals, "2026-12-03", goal, Archive::previousKey))
        assertEquals(0, Progress.streak(totals, "2026-11-30", goal, Archive::previousKey))
        assertEquals(1, Progress.streak(totals, "2026-11-28", goal, Archive::previousKey)) // 11-27 missing
    }

    @Test
    fun previousKeyCrossesMonthAndYear() {
        assertEquals("2026-11-30", Archive.previousKey("2026-12-01"))
        assertEquals("2025-12-31", Archive.previousKey("2026-01-01"))
    }

    @Test
    fun comparesDaysBeforeInstallWithRecentFinishedDays() {
        val totals = mapOf(
            "2026-11-27" to 6 * h, "2026-11-28" to 4 * h, // before install (backfilled)
            "2026-11-29" to 3 * h, "2026-11-30" to 2 * h, // after install
            "2026-12-01" to 9 * h, // today: excluded, still in progress
        )
        val c = Progress.compare(totals, installDayKey = "2026-11-29", todayKey = "2026-12-01")!!
        assertEquals(5 * h, c.beforeAvg)
        assertEquals(2, c.beforeDays)
        assertEquals(150 * 60_000L, c.afterAvg) // 2.5 h
        assertEquals(-50, c.changePercent)
        assertNull(Progress.compare(totals, installDayKey = "2026-11-27", todayKey = "2026-12-01")) // nothing before
    }
}
