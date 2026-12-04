package vinz.studio.autolockdevice.usage

import org.junit.Assert.assertEquals
import org.junit.Test
import vinz.studio.autolockdevice.limit.ScreenLimit
import vinz.studio.autolockdevice.usage.Usage.Ev
import vinz.studio.autolockdevice.usage.Usage.PAUSED
import vinz.studio.autolockdevice.usage.Usage.RESUMED
import vinz.studio.autolockdevice.usage.Usage.SCREEN_OFF

class UsageTest {
    private val min = 60_000L

    @Test
    fun sumsForegroundSpansPerApp() {
        val ev = listOf(
            Ev(RESUMED, "launcher", 0), Ev(PAUSED, "launcher", 1 * min),
            Ev(RESUMED, "ig", 1 * min), Ev(PAUSED, "ig", 11 * min),
            Ev(RESUMED, "launcher", 11 * min), Ev(PAUSED, "launcher", 12 * min),
            Ev(RESUMED, "ig", 12 * min), Ev(PAUSED, "ig", 17 * min),
        )
        assertEquals(mapOf("launcher" to 2 * min, "ig" to 15 * min), Usage.foreground(ev, 0, 60 * min))
    }

    @Test
    fun screenOffEndsTheSpanAndOpenAppRunsToNow() {
        val ev = listOf(
            Ev(RESUMED, "yt", 0), Ev(SCREEN_OFF, "android", 5 * min), // no PAUSED before screen off
            Ev(RESUMED, "wa", 30 * min), // still open
        )
        assertEquals(mapOf("yt" to 5 * min, "wa" to 10 * min), Usage.foreground(ev, 0, 40 * min))
    }

    @Test
    fun appOpenBeforeMidnightCountsFromDayStart() {
        // First event of the day is a PAUSED: the app was already in front at `from`.
        val ev = listOf(Ev(PAUSED, "tiktok", 100 + 20 * min), Ev(RESUMED, "launcher", 100 + 20 * min))
        assertEquals(
            mapOf("tiktok" to 20 * min, "launcher" to 1 * min),
            Usage.foreground(ev, 100, 100 + 21 * min),
        )
    }

    @Test
    fun overlappingActivityHandOffIsNotDoubleCounted() {
        // B resumes before A's pause arrives: A's late pause must not add time.
        val ev = listOf(Ev(RESUMED, "a", 0), Ev(RESUMED, "b", 5 * min), Ev(PAUSED, "a", 5 * min + 50), Ev(PAUSED, "b", 8 * min))
        assertEquals(mapOf("a" to 5 * min, "b" to 3 * min), Usage.foreground(ev, 0, 10 * min))
    }

    @Test
    fun limitThresholdIsRelativeToLastLock() {
        assertEquals(180 * min, ScreenLimit.threshold(180, null))
        // Locked at 3:05 of use: next lock after 15 more minutes of use.
        assertEquals(185 * min + ScreenLimit.BONUS, ScreenLimit.threshold(180, 185 * min))
        // Already far over (5:47) when the first lock fired: no instant relock when it ends.
        assertEquals(347 * min + ScreenLimit.BONUS, ScreenLimit.threshold(180, 347 * min))
        // Limit raised above the last lock + bonus: the new limit wins.
        assertEquals(360 * min, ScreenLimit.threshold(360, 185 * min))
    }
}
