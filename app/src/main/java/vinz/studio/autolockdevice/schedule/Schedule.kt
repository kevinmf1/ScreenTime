package vinz.studio.autolockdevice.schedule

import java.util.Calendar
import java.util.TimeZone

/**
 * A recurring lock window. [start]/[end] are minutes since midnight; end <= start means it runs
 * past midnight (22:00–06:00). [days] is a bitmask of Calendar.DAY_OF_WEEK for the day it *starts*.
 */
data class Schedule(val start: Int, val end: Int, val days: Int, val enabled: Boolean = true) {
    fun onDay(dow: Int) = days and (1 shl dow) != 0

    /** [start, end) millis of every window starting from yesterday through a week ahead. */
    fun windows(now: Long, tz: TimeZone = TimeZone.getDefault()): List<Pair<Long, Long>> =
        (-1..7).mapNotNull { offset ->
            val day = Calendar.getInstance(tz).apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, offset)
            }
            if (!onDay(day.get(Calendar.DAY_OF_WEEK))) return@mapNotNull null
            // Calendar fields (not +millis) so DST days still land on the wall-clock time.
            val s = (day.clone() as Calendar).apply { setClock(start / 60, start % 60) }.timeInMillis
            val e = (day.clone() as Calendar).apply {
                if (end <= start) add(Calendar.DAY_OF_YEAR, 1)
                setClock(end / 60, end % 60)
            }.timeInMillis
            s to e
        }

    private fun Calendar.setClock(h: Int, m: Int) {
        set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    companion object {
        const val EVERY_DAY = 0b11111110 // bits 1..7

        fun encode(list: List<Schedule>) = list.joinToString("\n") { "${it.start},${it.end},${it.days},${it.enabled}" }
        fun decode(s: String) = s.lines().mapNotNull { line ->
            val p = line.split(',')
            if (p.size != 4) return@mapNotNull null
            Schedule(
                p[0].toIntOrNull() ?: return@mapNotNull null,
                p[1].toIntOrNull() ?: return@mapNotNull null,
                p[2].toIntOrNull() ?: return@mapNotNull null,
                p[3].toBooleanStrictOrNull() ?: return@mapNotNull null,
            )
        }
    }
}
