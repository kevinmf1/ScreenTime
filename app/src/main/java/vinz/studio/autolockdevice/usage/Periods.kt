package vinz.studio.autolockdevice.usage

import vinz.studio.autolockdevice.i18n.tr

fun sumUsage(maps: List<Map<String, Long>>): Map<String, Long> {
    val out = HashMap<String, Long>()
    for (m in maps) for ((k, v) in m) out[k] = (out[k] ?: 0) + v
    return out
}

/** One bar of the chart: a day (week/month view) or a calendar month (year view). */
class Bucket(val start: Long, val usage: Map<String, Long>, val days: Int, val approx: Boolean)

enum class Range {
    WEEK, MONTH, YEAR;

    val label
        get() = when (this) {
            WEEK -> tr("Minggu", "Week")
            MONTH -> tr("Bulan", "Month")
            YEAR -> tr("Tahun", "Year")
        }
    val title
        get() = when (this) {
            WEEK -> tr("7 hari terakhir", "last 7 days")
            MONTH -> tr("30 hari terakhir", "last 30 days")
            YEAR -> tr("12 bulan terakhir", "last 12 months")
        }
}

object Periods {
    /**
     * Pure: builds the bars from archived days, today's live usage and (year view only) the system's
     * monthly summaries for months from before archiving started, which are marked approximate.
     */
    fun build(
        range: Range,
        now: Long,
        archive: Map<String, Map<String, Long>>,
        today: Map<String, Long>,
        systemMonthly: Map<Long, Map<String, Long>>,
    ): List<Bucket> {
        fun day(back: Int): Bucket {
            val start = Usage.dayStart(now, -back)
            return Bucket(start, if (back == 0) today else archive[Archive.key(start)] ?: emptyMap(), 1, false)
        }
        return when (range) {
            Range.WEEK -> (6 downTo 0).map(::day)
            Range.MONTH -> (29 downTo 0).map(::day)
            Range.YEAR -> {
                val todayStart = Usage.dayStart(now)
                val firstArchived = archive.keys.firstOrNull()
                (11 downTo 0).map { back ->
                    val mStart = Archive.monthStart(now, -back)
                    val mEnd = minOf(Archive.monthStart(now, -back + 1), todayStart + 1)
                    val dayStarts = generateSequence(mStart) { Usage.dayStart(it, 1) }.takeWhile { it < mEnd }.toList()
                    val exact = sumUsage(dayStarts.map { if (it == todayStart) today else archive[Archive.key(it)] ?: emptyMap() })
                    // Fully covered by our archive → exact; otherwise fall back to the system's estimate.
                    val covered = firstArchived != null && firstArchived <= Archive.key(mStart)
                    val sys = systemMonthly[mStart]
                    when {
                        covered -> Bucket(mStart, exact, dayStarts.size, false)
                        sys != null && sys.values.sum() >= exact.values.sum() -> Bucket(mStart, sys, dayStarts.size, true)
                        else -> Bucket(mStart, exact, dayStarts.size, exact.isNotEmpty())
                    }
                }
            }
        }
    }
}
