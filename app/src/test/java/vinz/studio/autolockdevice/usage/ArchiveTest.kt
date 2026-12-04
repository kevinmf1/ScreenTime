package vinz.studio.autolockdevice.usage

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveTest {
    private val min = 60_000L

    private fun at(y: Int, m: Int, d: Int, h: Int = 12) = Calendar.getInstance().apply { clear(); set(y, m, d, h, 0) }.timeInMillis
    private val now = at(2026, Calendar.DECEMBER, 3, 15) // Thursday

    @Test
    fun lineRoundTripAndGarbage() {
        val usage = mapOf("com.instagram.android" to 95 * min, "com.whatsapp" to 12 * min)
        assertEquals("2026-12-02" to usage, Archive.decodeLine(Archive.encodeLine("2026-12-02", usage)))
        assertEquals("2026-12-02" to emptyMap<String, Long>(), Archive.decodeLine("2026-12-02\t"))
        assertNull(Archive.decodeLine("garbage"))
        assertNull(Archive.decodeLine("2026-12-02\tpkg=notanumber"))
    }

    @Test
    fun weekAndMonthUseArchivedDaysPlusLiveToday() {
        val archive = mapOf(
            "2026-12-02" to mapOf("ig" to 60 * min),
            "2026-11-04" to mapOf("yt" to 30 * min), // 29 days back: in month view, not in week view
        )
        val today = mapOf("ig" to 10 * min)
        val week = Periods.build(Range.WEEK, now, archive, today, emptyMap())
        assertEquals(7, week.size)
        assertEquals(today, week.last().usage)
        assertEquals(60 * min, week[5].usage["ig"])
        assertEquals(70 * min, sumUsage(week.map { it.usage })["ig"])
        assertNull(sumUsage(week.map { it.usage })["yt"])

        val month = Periods.build(Range.MONTH, now, archive, today, emptyMap())
        assertEquals(30, month.size)
        assertEquals(30 * min, month.first().usage["yt"])
    }

    @Test
    fun yearIsExactWhenArchivedElseSystemEstimate() {
        val archive = mapOf("2026-11-27" to mapOf("ig" to 20 * min), "2026-12-01" to mapOf("ig" to 40 * min))
        val today = mapOf("ig" to 5 * min)
        val octStart = Archive.monthStart(now, -2)
        val novStart = Archive.monthStart(now, -1)
        val system = mapOf(octStart to mapOf("yt" to 900 * min), novStart to mapOf("ig" to 600 * min))
        val year = Periods.build(Range.YEAR, now, archive, today, system)

        assertEquals(12, year.size)
        val dec = year[11]
        assertFalse(dec.approx) // archive starts before Dec 1 → exact
        assertEquals(45 * min, dec.usage["ig"])
        assertEquals(3, dec.days)
        val nov = year[10]
        assertTrue(nov.approx) // archive starts Nov 27 → system estimate used
        assertEquals(600 * min, nov.usage["ig"])
        assertEquals(30, nov.days)
        assertTrue(year[9].approx)
        assertEquals(900 * min, year[9].usage["yt"])
        assertTrue(year[0].usage.isEmpty()) // nothing known a year ago
    }

    @Test
    fun monthStartHandlesYearBoundary() {
        assertEquals(at(2026, Calendar.JANUARY, 1, 0), Archive.monthStart(now, -11))
        assertEquals(at(2027, Calendar.JANUARY, 1, 0), Archive.monthStart(now, 1))
    }

    @Test
    fun csvRoundTripAndBadRows() {
        val days = mapOf("2026-11-30" to mapOf("com.instagram.android" to 95 * min), "2026-12-01" to mapOf("a.b" to 1L, "c.d" to 2L))
        assertEquals(days, Archive.fromCsv(Archive.toCsv(days)))
        val messy = "date,package,milliseconds\r\n2026-12-01,a.b,100\r\nnot,a,row\n2026-13-xx,a.b,5\n" +
            "2026-12-01,bad pkg,5\n2026-12-01,a.b,-1\n2026-12-01,a.b,99999999999\n2026-12-01,a.b,50\n"
        assertEquals(mapOf("2026-12-01" to mapOf("a.b" to 150L)), Archive.fromCsv(messy)) // CRLF ok, dupes summed
    }

    @Test
    fun importOnlyFillsGapsAndSkipsToday() {
        val local = mapOf("2026-12-01" to mapOf("ig" to 10 * min))
        val imported = mapOf(
            "2026-12-01" to mapOf("ig" to 999 * min), // local wins
            "2025-06-15" to mapOf("yt" to 30 * min), // gap: added
            "2026-12-03" to mapOf("ig" to 5 * min), // today: ignored (computed live)
        )
        val merged = Archive.merge(local, imported, "2026-12-03")
        assertEquals(setOf("2025-06-15", "2026-12-01"), merged.keys)
        assertEquals(10 * min, merged["2026-12-01"]!!["ig"])
    }
}
