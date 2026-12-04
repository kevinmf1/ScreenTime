package vinz.studio.autolockdevice.usage

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.util.AtomicFile
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TreeMap
import vinz.studio.autolockdevice.lock.BootReceiver

/**
 * Android keeps raw usage events for only ~7 days, so finished days are summarised into our own
 * file (one line per day: "2026-12-03<TAB>pkg=ms;pkg=ms") to show months and a year.
 */
object Archive {
    private const val FILE = "usage_archive.tsv"
    private const val KEEP_DAYS = 400
    private const val BACKFILL_DAYS = 6 // the 7th day back may already be partly purged by the system
    const val ACTION_ARCHIVE = "vinz.studio.autolockdevice.ARCHIVE_ALARM"

    fun key(dayStart: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(dayStart))

    /** The archive key of the day before [key]. */
    fun previousKey(key: String): String =
        key(Usage.dayStart(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key)!!.time, -1))

    fun encodeLine(key: String, usage: Map<String, Long>) =
        key + "\t" + usage.entries.joinToString(";") { "${it.key}=${it.value}" }

    fun decodeLine(line: String): Pair<String, Map<String, Long>>? {
        val parts = line.split('\t')
        if (parts.size != 2 || parts[0].length != 10) return null
        val usage = parts[1].split(';').filter { it.isNotEmpty() }.associate { kv ->
            val i = kv.lastIndexOf('=')
            if (i <= 0) return null
            kv.substring(0, i) to (kv.substring(i + 1).toLongOrNull() ?: return null)
        }
        return parts[0] to usage
    }

    private fun file(c: Context) = AtomicFile(File(c.filesDir, FILE))

    fun load(c: Context): TreeMap<String, Map<String, Long>> = TreeMap<String, Map<String, Long>>().apply {
        try {
            file(c).readFully().decodeToString().lineSequence().mapNotNull(::decodeLine).forEach { (k, v) -> put(k, v) }
        } catch (_: Exception) { // no file yet, or storage still locked after boot
        }
    }

    /** Archives any finished day of the last week that isn't stored yet, then arms tomorrow's run. */
    @Synchronized
    fun sync(c: Context) {
        scheduleNext(c)
        // Before the first unlock after boot, neither our files nor usage stats are readable.
        if (!c.getSystemService(UserManager::class.java).isUserUnlocked || !Usage.hasAccess(c)) return
        val days = load(c)
        val now = System.currentTimeMillis()
        var added = false
        for (back in 1..BACKFILL_DAYS) {
            val start = Usage.dayStart(now, -back)
            val k = key(start)
            if (k in days) continue
            // ponytail: apps under a minute are dropped to keep a year of lines small (~hundreds of KB).
            days[k] = Usage.between(c, start, Usage.dayStart(now, -back + 1)).filterValues { it >= 60_000 }
            added = true
        }
        // Background run: a failed write (disk full) is retried tomorrow, not a crash.
        if (added) runCatching { save(c, days) }
    }

    private fun save(c: Context, days: TreeMap<String, Map<String, Long>>) {
        while (days.size > KEEP_DAYS) days.pollFirstEntry()
        val f = file(c)
        val out = f.startWrite()
        try {
            out.write(days.entries.joinToString("\n") { encodeLine(it.key, it.value) }.toByteArray())
            f.finishWrite(out)
        } catch (e: Exception) {
            f.failWrite(out)
            throw e
        }
    }

    // ---------- CSV export / import ----------

    private const val CSV_HEADER = "date,package,milliseconds"
    private val DATE = Regex("""\d{4}-\d{2}-\d{2}""")
    private val PACKAGE = Regex("""[A-Za-z0-9_.]+""")

    /** One row per app per day; readable in any spreadsheet. */
    fun toCsv(days: Map<String, Map<String, Long>>) = buildString {
        append(CSV_HEADER).append('\n')
        for ((day, usage) in days.toSortedMap()) for ((pkg, ms) in usage) append("$day,$pkg,$ms\n")
    }

    /** Parses [toCsv] output; invalid rows are skipped, not fatal (a hand-edited file shouldn't block import). */
    fun fromCsv(text: String): Map<String, Map<String, Long>> {
        val out = TreeMap<String, MutableMap<String, Long>>()
        for (line in text.lineSequence()) {
            val p = line.trim().split(',')
            if (p.size != 3 || !DATE.matches(p[0]) || !PACKAGE.matches(p[1])) continue
            val ms = p[2].toLongOrNull()?.takeIf { it in 0..86_400_000 } ?: continue
            out.getOrPut(p[0]) { HashMap() }.merge(p[1], ms, Long::plus)
        }
        return out
    }

    /**
     * Imported days only fill gaps: a day already in the local archive came from this phone's own
     * system data and wins. Today/future days are ignored since today is always computed live.
     */
    fun merge(local: Map<String, Map<String, Long>>, imported: Map<String, Map<String, Long>>, todayKey: String) =
        TreeMap(local).apply {
            for ((day, usage) in imported) if (day < todayKey && day !in this) put(day, usage)
        }

    fun exportCsv(c: Context): Pair<String, Int> {
        sync(c)
        val days = load(c)
        return toCsv(days) to days.size
    }

    /** Returns how many new days were added. */
    @Synchronized
    fun importCsv(c: Context, text: String): Int {
        val local = load(c)
        val merged = merge(local, fromCsv(text), key(Usage.dayStart(System.currentTimeMillis())))
        val added = merged.size - local.size
        if (added > 0) save(c, merged)
        return added
    }

    /** Non-wakeup alarm: runs at ~00:30 or whenever the phone next wakes, whichever is later. */
    private fun scheduleNext(c: Context) {
        val pi = PendingIntent.getBroadcast(
            c, 2, Intent(c, BootReceiver::class.java).setAction(ACTION_ARCHIVE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val at = Usage.dayStart(System.currentTimeMillis(), 1) + 30 * 60_000
        c.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, at, pi)
    }

    /** The system's own monthly summaries (kept ~12 months), keyed by the calendar month they mostly cover. */
    fun systemMonthly(c: Context, from: Long, to: Long): Map<Long, Map<String, Long>> = try {
        c.getSystemService(UsageStatsManager::class.java)
            .queryUsageStats(UsageStatsManager.INTERVAL_MONTHLY, from, to)
            .groupBy { monthStart((it.firstTimeStamp + it.lastTimeStamp) / 2) }
            .mapValues { (_, stats) ->
                stats.groupBy { it.packageName }.mapValues { (_, s) -> s.sumOf { it.totalTimeInForeground } }
                    .filterValues { it >= 60_000 }
            }
    } catch (_: Exception) {
        emptyMap()
    }

    fun monthStart(t: Long, offsetMonths: Int = 0): Long = Calendar.getInstance().apply {
        timeInMillis = Usage.dayStart(t)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, offsetMonths)
    }.timeInMillis
}
