package vinz.studio.autolockdevice.schedule

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduleTest {
    private val tz = TimeZone.getTimeZone("Asia/Jakarta")

    // 2026-12-03 is a Thursday.
    private fun at(day: Int, h: Int, m: Int = 0) = Calendar.getInstance(tz).apply {
        clear(); set(2026, Calendar.DECEMBER, day, h, m)
    }.timeInMillis

    private fun bit(dow: Int) = 1 shl dow

    @Test
    fun overnightWindowRunsPastMidnightFromStartDay() {
        val night = Schedule(22 * 60, 6 * 60, bit(Calendar.WEDNESDAY))
        // Wed 22:00 -> Thu 06:00
        assertEquals(at(3, 6), Scheduler.activeEnd(listOf(night), at(3, 2), tz))
        assertNull(Scheduler.activeEnd(listOf(night), at(3, 6), tz)) // end is exclusive
        assertNull(Scheduler.activeEnd(listOf(night), at(3, 23), tz)) // Thursday not selected
        assertEquals(at(9, 22), Scheduler.nextStart(listOf(night), at(3, 7), tz)) // next Wednesday
    }

    @Test
    fun sameDayWindowAndDisabledSchedules() {
        val study = Schedule(19 * 60, 21 * 60, Schedule.EVERY_DAY)
        assertEquals(at(3, 21), Scheduler.activeEnd(listOf(study), at(3, 20), tz))
        assertNull(Scheduler.activeEnd(listOf(study), at(3, 18, 59), tz))
        assertEquals(at(3, 19), Scheduler.nextStart(listOf(study), at(3, 10), tz))
        assertEquals(at(4, 19), Scheduler.nextStart(listOf(study), at(3, 20), tz))
        assertNull(Scheduler.activeEnd(listOf(study.copy(enabled = false)), at(3, 20), tz))
        assertNull(Scheduler.nextStart(listOf(study.copy(enabled = false)), at(3, 20), tz))
    }

    @Test
    fun overlappingWindowsUseLatestEnd() {
        val a = Schedule(20 * 60, 22 * 60, Schedule.EVERY_DAY)
        val b = Schedule(21 * 60, 23 * 60, Schedule.EVERY_DAY)
        assertEquals(at(3, 23), Scheduler.activeEnd(listOf(a, b), at(3, 21, 30), tz))
    }

    @Test
    fun keepsWallClockAcrossDst() {
        val ny = TimeZone.getTimeZone("America/New_York") // DST ends 2026-11-01 02:00
        val s = Schedule(22 * 60, 6 * 60, Schedule.EVERY_DAY)
        val sat = Calendar.getInstance(ny).apply { clear(); set(2026, Calendar.OCTOBER, 31, 23, 0) }.timeInMillis
        val sunSix = Calendar.getInstance(ny).apply { clear(); set(2026, Calendar.NOVEMBER, 1, 6, 0) }.timeInMillis
        assertEquals(sunSix, Scheduler.activeEnd(listOf(s), sat, ny)) // 8 wall-clock hours, 9 real
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val list = listOf(Schedule(1320, 360, Schedule.EVERY_DAY), Schedule(60, 120, bit(Calendar.MONDAY), false))
        assertEquals(list, Schedule.decode(Schedule.encode(list)))
        assertEquals(emptyList<Schedule>(), Schedule.decode(""))
        assertEquals(1, Schedule.decode("1,2,3,true\ngarbage\n1,2,x,true").size)
    }
}
