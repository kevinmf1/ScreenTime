package vinz.studio.autolockdevice.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroTest {
    private val min = 60_000L
    private val p = Pomodoro(start = 0, focusMinutes = 25, breakMinutes = 5, cycles = 3)

    @Test
    fun focusBlocksAreSeparatedByBreaks() {
        assertEquals(listOf(0L to 25 * min, 30 * min to 55 * min, 60 * min to 85 * min), p.windows())
        assertEquals(85 * min, p.end) // no break after the last block
    }

    @Test
    fun knowsWhereInTheSessionItIs() {
        assertEquals(1, p.focusNumber(0))
        assertNull(p.focusNumber(27 * min)) // break
        assertEquals(30 * min to 2, p.nextFocus(27 * min))
        assertEquals(3, p.focusNumber(84 * min))
        assertNull(p.nextFocus(61 * min)) // in the last block
        assertTrue(p.isRunning(84 * min))
        assertFalse(p.isRunning(85 * min))
    }

    @Test
    fun schedulerLocksForTheCurrentBlockAndWakesForTheNext() {
        val w = p.windows()
        assertEquals(25 * min, Scheduler.windowEnd(w, 10 * min))
        assertNull(Scheduler.windowEnd(w, 27 * min))
        assertEquals(30 * min, Scheduler.windowStart(w, 27 * min))
        assertNull(Scheduler.windowStart(w, 61 * min))
    }
}
