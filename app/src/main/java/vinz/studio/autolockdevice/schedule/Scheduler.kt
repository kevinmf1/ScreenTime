package vinz.studio.autolockdevice.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.TimeZone
import vinz.studio.autolockdevice.commitment.Commitment
import vinz.studio.autolockdevice.lock.BootReceiver
import vinz.studio.autolockdevice.lock.LockService
import vinz.studio.autolockdevice.lock.LockState

object Scheduler {
    /** Latest end among [windows] that contain [now], or null if none is running. */
    fun windowEnd(windows: List<Pair<Long, Long>>, now: Long) =
        windows.filter { (s, e) -> now in s until e }.maxOfOrNull { it.second }

    fun windowStart(windows: List<Pair<Long, Long>>, now: Long) =
        windows.map { it.first }.filter { it > now }.minOrNull()

    private fun scheduleWindows(list: List<Schedule>, now: Long, tz: TimeZone) =
        list.filter { it.enabled }.flatMap { it.windows(now, tz) }

    /** Latest end among enabled windows that contain [now], or null if none is running. */
    fun activeEnd(list: List<Schedule>, now: Long, tz: TimeZone = TimeZone.getDefault()) =
        windowEnd(scheduleWindows(list, now, tz), now)

    fun nextStart(list: List<Schedule>, now: Long, tz: TimeZone = TimeZone.getDefault()) =
        windowStart(scheduleWindows(list, now, tz), now)

    /**
     * Single entry point: locks now if a window is running (extending a shorter manual lock),
     * keeps an existing lock's service alive, and arms one alarm for the next window start.
     */
    fun sync(c: Context) {
        Commitment.applyDue(c)
        val now = System.currentTimeMillis()
        // Schedules and a running focus session are both just lock windows.
        val windows = scheduleWindows(LockState.schedules(c), now, TimeZone.getDefault()) +
            (LockState.pomodoro(c)?.windows() ?: emptyList())
        val end = windowEnd(windows, now)
        when {
            end != null && end > LockState.endAt(c) -> LockState.startUntil(c, end)
            LockState.isLocked(c) -> LockService.start(c)
        }

        val am = c.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            c, 0, Intent(c, BootReceiver::class.java).setAction(ACTION_ALARM),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val next = windowStart(windows, now)
        when {
            next == null -> am.cancel(pi)
            canExact(c) -> am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
            // ponytail: inexact fallback can fire minutes late and can't start the relock
            // service on Android 12+; the Jadwal screen asks for the exact-alarm permission.
            else -> am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
        }
    }

    fun canExact(c: Context) =
        Build.VERSION.SDK_INT < 31 || c.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    const val ACTION_ALARM = "vinz.studio.autolockdevice.SCHEDULE_ALARM"
}
