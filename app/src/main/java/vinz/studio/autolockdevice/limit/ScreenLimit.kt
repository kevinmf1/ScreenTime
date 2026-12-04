package vinz.studio.autolockdevice.limit

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import vinz.studio.autolockdevice.commitment.Commitment
import vinz.studio.autolockdevice.lock.BootReceiver
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.schedule.Scheduler
import vinz.studio.autolockdevice.usage.Usage

/**
 * "After X of screen time today, lock for Y." After each limit-lock, another [BONUS] of use
 * triggers the next one, so finishing a lock doesn't open the rest of the day.
 *
 * No background service: one alarm at the earliest moment the threshold could be reached
 * (now + remaining budget, assuming non-stop use). It fires early whenever the screen was off;
 * each firing recomputes and re-arms.
 */
object ScreenLimit {
    const val BONUS = 15 * 60_000L

    /**
     * Usage (ms) at which the next lock fires: the limit, or [BONUS] past the usage at the last
     * limit-lock today. Relative to that lock, not to the limit, so ending a lock while already far
     * over doesn't relock instantly.
     */
    fun threshold(limitMinutes: Int, lastLockUsage: Long?) =
        maxOf(limitMinutes * 60_000L, (lastLockUsage ?: Long.MIN_VALUE / 2) + BONUS)

    fun sync(c: Context) {
        Commitment.applyDue(c)
        val am = c.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            c, 1, Intent(c, BootReceiver::class.java).setAction(ACTION_LIMIT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val cfg = LockState.limit(c)
        if (!cfg.enabled || !Usage.hasAccess(c)) {
            am.cancel(pi)
            return
        }
        val now = System.currentTimeMillis()
        val day = Usage.dayStart(now)
        var last = LockState.limitLastLockUsage(c, day)
        // Our own countdown screen is "screen on" but not use; don't let it count.
        val used = usedToday(c, now)

        if (used >= threshold(cfg.limitMinutes, last) && !LockState.isLocked(c)) {
            last = used
            LockState.setLimitLastLockUsage(c, day, used)
            LockState.start(c, cfg.lockMinutes.toLong())
        }

        val left = (threshold(cfg.limitMinutes, last) - used).coerceAtLeast(60_000)
        val at = maxOf(now, LockState.endAt(c)) + left
        if (Scheduler.canExact(c)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    fun usedToday(c: Context, now: Long = System.currentTimeMillis()) =
        Usage.today(c, now).filterKeys { it != c.packageName }.values.sum()

    const val ACTION_LIMIT ="vinz.studio.autolockdevice.LIMIT_ALARM"
}
