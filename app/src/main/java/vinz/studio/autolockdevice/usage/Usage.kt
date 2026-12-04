package vinz.studio.autolockdevice.usage

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import java.util.Calendar

/** Screen time per app, computed from raw UsageEvents the same way Digital Wellbeing does. */
object Usage {
    // UsageEvents.Event constants; spelled out because ACTIVITY_* are API 29 names for the same values.
    const val RESUMED = 1 // MOVE_TO_FOREGROUND
    const val PAUSED = 2 // MOVE_TO_BACKGROUND
    const val SCREEN_OFF = 16 // SCREEN_NON_INTERACTIVE
    const val SHUTDOWN = 26 // DEVICE_SHUTDOWN

    data class Ev(val type: Int, val pkg: String, val time: Long)

    /**
     * Foreground millis per package within [from, to). Pure, so it is unit tested.
     * An app already open at [from] shows up only as a PAUSED with no RESUMED before it.
     */
    fun foreground(events: List<Ev>, from: Long, to: Long): Map<String, Long> {
        val out = HashMap<String, Long>()
        var cur: String? = null
        var since = from
        var seenAny = false
        fun close(t: Long) {
            cur?.let { out[it] = (out[it] ?: 0) + (t - since) }
            cur = null
        }
        for (e in events) {
            when (e.type) {
                RESUMED -> { close(e.time); cur = e.pkg; since = e.time }
                PAUSED -> if (cur == e.pkg) close(e.time) else if (!seenAny) out[e.pkg] = (out[e.pkg] ?: 0) + (e.time - from)
                SCREEN_OFF, SHUTDOWN -> close(e.time)
                else -> continue
            }
            seenAny = true
        }
        close(to)
        return out
    }

    fun dayStart(t: Long, offsetDays: Int = 0): Long = Calendar.getInstance().apply {
        timeInMillis = t
        add(Calendar.DAY_OF_YEAR, offsetDays)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun hasAccess(c: Context): Boolean {
        val ops = c.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            c.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        } else mode == AppOpsManager.MODE_ALLOWED
    }

    /** Usage for [from, to). Empty if access is missing or the user is still locked after boot. */
    fun between(c: Context, from: Long, to: Long): Map<String, Long> = try {
        val events = c.getSystemService(UsageStatsManager::class.java).queryEvents(from, to)
        val list = ArrayList<Ev>()
        val e = UsageEvents.Event()
        while (events.getNextEvent(e)) {
            if (e.eventType == RESUMED || e.eventType == PAUSED || e.eventType == SCREEN_OFF || e.eventType == SHUTDOWN) {
                list += Ev(e.eventType, e.packageName, e.timeStamp)
            }
        }
        foreground(list, from, to)
    } catch (_: Exception) {
        emptyMap()
    }

    fun today(c: Context, now: Long = System.currentTimeMillis()) = between(c, dayStart(now), now)

    fun launcherPackage(c: Context): String? = c.packageManager
        .resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
        ?.activityInfo?.packageName
}
