package vinz.studio.autolockdevice.lock

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import vinz.studio.autolockdevice.AdminReceiver
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.limit.ScreenLimit
import vinz.studio.autolockdevice.schedule.Pomodoro
import vinz.studio.autolockdevice.schedule.Schedule
import vinz.studio.autolockdevice.schedule.Scheduler

/** End time lives in device-protected storage so it is readable right after boot, before the PIN is entered. */
object LockState {
    private fun prefs(c: Context) =
        c.createDeviceProtectedStorageContext().getSharedPreferences("lock", Context.MODE_PRIVATE)

    const val MAX_MINUTES = 8 * 60

    fun endAt(c: Context) = prefs(c).getLong("endAt", 0)
    fun total(c: Context) = prefs(c).getLong("total", 0)
    fun remaining(c: Context) = (endAt(c) - System.currentTimeMillis()).coerceAtLeast(0)
    fun isLocked(c: Context) = remaining(c) > 0

    fun message(c: Context) = prefs(c).getString("message", null) ?: tr("Istirahat dulu dari HP.", "Take a break from your phone.")
    fun setMessage(c: Context, msg: String) = prefs(c).edit().putString("message", msg).apply()

    /** Duration used by the Quick Settings tile and the home-screen widget. */
    fun quickMinutes(c: Context) = prefs(c).getInt("quickMinutes", 30)
    fun setQuickMinutes(c: Context, m: Int) = prefs(c).edit().putInt("quickMinutes", m).commit()

    /** Daily screen-time goal for the streak on the Statistics tab (separate from the enforced limit). */
    fun goalMinutes(c: Context) = prefs(c).getInt("goalMinutes", 180)
    fun setGoalMinutes(c: Context, m: Int) = prefs(c).edit().putInt("goalMinutes", m).apply()

    fun vendorSeen(c: Context) = prefs(c).getBoolean("vendorSeen", false)
    fun setVendorSeen(c: Context) = prefs(c).edit().putBoolean("vendorSeen", true).apply()

    data class Session(val startAt: Long, val minutes: Long)

    const val HISTORY_MAX = 100

    fun history(c: Context) = decode(prefs(c).getString("history", "")!!)

    fun start(c: Context, minutes: Long) = startUntil(c, System.currentTimeMillis() + minutes * 60_000)

    fun startUntil(c: Context, endAt: Long) {
        val now = System.currentTimeMillis()
        val minutes = (endAt - now + 59_999) / 60_000
        val history = (history(c) + Session(now, minutes)).takeLast(HISTORY_MAX)
        prefs(c).edit()
            .putLong("endAt", endAt)
            .putLong("total", endAt - now)
            .putString("history", encode(history))
            .commit() // sync: must be on disk before the screen goes off
        LockService.start(c)
        lockNow(c)
    }

    data class Limit(val enabled: Boolean, val limitMinutes: Int, val lockMinutes: Int)

    fun limit(c: Context) = prefs(c).let {
        Limit(it.getBoolean("limitOn", false), it.getInt("limitMin", 180), it.getInt("limitLockMin", 60))
    }
    fun setLimit(c: Context, l: Limit) {
        prefs(c).edit().putBoolean("limitOn", l.enabled).putInt("limitMin", l.limitMinutes)
            .putInt("limitLockMin", l.lockMinutes).commit()
        ScreenLimit.sync(c)
    }
    /** Today's usage (ms) when the last limit-lock fired today, or null if none fired yet today. */
    fun limitLastLockUsage(c: Context, day: Long) =
        prefs(c).takeIf { it.getLong("limitDay", 0) == day }?.getLong("limitBase", -1)?.takeIf { it >= 0 }
    fun setLimitLastLockUsage(c: Context, day: Long, usage: Long) =
        prefs(c).edit().putLong("limitDay", day).putLong("limitBase", usage).commit()

    // ---------- commitment (see Commitment.kt) ----------

    fun pendingSchedules(c: Context): Pair<List<Schedule>, Long>? = prefs(c).let { p ->
        val at = p.getLong("pendingSchedulesAt", 0)
        if (at == 0L) null else Schedule.decode(p.getString("pendingSchedules", "")!!) to at
    }
    fun setPendingSchedules(c: Context, list: List<Schedule>, at: Long) = prefs(c).edit()
        .putString("pendingSchedules", Schedule.encode(list)).putLong("pendingSchedulesAt", at).commit()
    fun clearPendingSchedules(c: Context) =
        prefs(c).edit().remove("pendingSchedules").remove("pendingSchedulesAt").commit()

    fun pendingLimit(c: Context): Pair<Limit, Long>? = prefs(c).let { p ->
        val at = p.getLong("pendingLimitAt", 0)
        if (at == 0L) null
        else Limit(p.getBoolean("pendingLimitOn", false), p.getInt("pendingLimitMin", 180), p.getInt("pendingLimitLockMin", 60)) to at
    }
    fun setPendingLimit(c: Context, l: Limit, at: Long) = prefs(c).edit()
        .putBoolean("pendingLimitOn", l.enabled).putInt("pendingLimitMin", l.limitMinutes)
        .putInt("pendingLimitLockMin", l.lockMinutes).putLong("pendingLimitAt", at).commit()
    fun clearPendingLimit(c: Context) = prefs(c).edit()
        .remove("pendingLimitOn").remove("pendingLimitMin").remove("pendingLimitLockMin").remove("pendingLimitAt").commit()

    /** Opt-in: a deactivation attempt from system Settings triggers a lock (see AdminReceiver). */
    fun strictMode(c: Context) = prefs(c).getBoolean("strictMode", false)
    fun setStrictMode(c: Context, on: Boolean) = prefs(c).edit().putBoolean("strictMode", on).commit()
    fun pendingStrictOffAt(c: Context) = prefs(c).getLong("pendingStrictOffAt", 0).takeIf { it > 0 }
    fun setPendingStrictOffAt(c: Context, at: Long) = prefs(c).edit().putLong("pendingStrictOffAt", at).commit()

    fun adminRequestAt(c: Context) = prefs(c).getLong("adminRequestAt", 0)
    fun setAdminRequestAt(c: Context, t: Long) = prefs(c).edit().putLong("adminRequestAt", t).commit()

    /** The focus session, kept until a new one replaces it (a finished one simply has no future windows). */
    fun pomodoro(c: Context): Pomodoro? = prefs(c).let { p ->
        val start = p.getLong("pomoStart", 0)
        if (start == 0L) null
        else Pomodoro(start, p.getInt("pomoFocus", 25), p.getInt("pomoBreak", 5), p.getInt("pomoCycles", 4))
    }

    fun startPomodoro(c: Context, focusMinutes: Int, breakMinutes: Int, cycles: Int) {
        prefs(c).edit().putLong("pomoStart", System.currentTimeMillis()).putInt("pomoFocus", focusMinutes)
            .putInt("pomoBreak", breakMinutes).putInt("pomoCycles", cycles).commit()
        Scheduler.sync(c) // the first focus block is already running: locks now and arms the next block
    }

    fun schedules(c: Context) = Schedule.decode(prefs(c).getString("schedules", "")!!)
    fun setSchedules(c: Context, list: List<Schedule>) {
        prefs(c).edit().putString("schedules", Schedule.encode(list)).commit()
        Scheduler.sync(c)
    }

    fun encode(list: List<Session>) = list.joinToString("\n") { "${it.startAt},${it.minutes}" }
    fun decode(s: String) = s.lines().mapNotNull { line ->
        val (a, b) = line.split(',').takeIf { it.size == 2 } ?: return@mapNotNull null
        Session(a.toLongOrNull() ?: return@mapNotNull null, b.toLongOrNull() ?: return@mapNotNull null)
    }

    fun admin(c: Context) = ComponentName(c, AdminReceiver::class.java)
    fun lockNow(c: Context) {
        val dpm = c.getSystemService(DevicePolicyManager::class.java)
        if (dpm.isAdminActive(admin(c))) dpm.lockNow()
    }
}
