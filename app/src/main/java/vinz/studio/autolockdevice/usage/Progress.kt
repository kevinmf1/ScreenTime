package vinz.studio.autolockdevice.usage

/** Pure helpers for the motivation card, fed with daily totals keyed like the archive ("2026-12-03"). */
object Progress {
    /**
     * Consecutive finished days, counting back from [yesterdayKey], whose screen time stayed within
     * [goalMs]. A day missing from the archive (phone off for a week, no usage access) ends the streak.
     */
    fun streak(totals: Map<String, Long>, yesterdayKey: String, goalMs: Long, previousKey: (String) -> String): Int {
        var n = 0
        var day = yesterdayKey
        while (true) {
            val total = totals[day] ?: return n
            if (total > goalMs) return n
            n++
            day = previousKey(day)
        }
    }

    data class Comparison(val beforeAvg: Long, val beforeDays: Int, val afterAvg: Long, val afterDays: Int) {
        /** Change in percent, negative when screen time went down. */
        val changePercent: Int get() = if (beforeAvg == 0L) 0 else ((afterAvg - beforeAvg) * 100 / beforeAvg).toInt()
    }

    /**
     * Average daily screen time before the app was installed (the archive backfills ~6 days on first run)
     * versus the latest finished days since then (up to [recentDays]). Null until both sides have data.
     */
    fun compare(totals: Map<String, Long>, installDayKey: String, todayKey: String, recentDays: Int = 7): Comparison? {
        val before = totals.filterKeys { it < installDayKey }.values
        val after = totals.filterKeys { it >= installDayKey && it < todayKey }.toSortedMap().values.toList().takeLast(recentDays)
        if (before.isEmpty() || after.isEmpty()) return null
        return Comparison(before.sum() / before.size, before.size, after.sum() / after.size, after.size)
    }
}
