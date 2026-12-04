package vinz.studio.autolockdevice.lock

import org.junit.Assert.assertEquals
import org.junit.Test
import vinz.studio.autolockdevice.ui.formatClock
import vinz.studio.autolockdevice.ui.formatMinutes

class LockStateTest {
    @Test
    fun historyRoundTripsAndSkipsGarbage() {
        val list = listOf(LockState.Session(1000, 10), LockState.Session(2000, 60))
        assertEquals(list, LockState.decode(LockState.encode(list)))
        assertEquals(emptyList<LockState.Session>(), LockState.decode(""))
        assertEquals(listOf(LockState.Session(5, 1)), LockState.decode("x,1\n5,1\nbroken"))
    }

    @Test
    fun formatsDurations() {
        assertEquals("09:59", formatClock(599_000))
        assertEquals("10:00", formatClock(599_001)) // rounds up: never shows 00:00 while still locked
        assertEquals("1:00:00", formatClock(3_600_000))
        assertEquals("1 jam 30 menit", formatMinutes(90))
        assertEquals("2 jam", formatMinutes(120))
        assertEquals("45 menit", formatMinutes(45))
    }
}
