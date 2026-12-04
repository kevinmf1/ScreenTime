package vinz.studio.autolockdevice.commitment

import android.content.Context
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.schedule.Schedule

/**
 * Anti-impulse rule: making things stricter applies now, loosening them waits.
 * - Schedules / daily limit: a loosening change is stored as "pending" and applies after [DELAY].
 * - Device Admin: deactivating needs a request, then [ADMIN_WAIT], then a [ADMIN_WINDOW] to do it.
 */
object Commitment {
    const val DELAY = 24 * 3_600_000L
    const val ADMIN_WAIT = 15 * 60_000L
    const val ADMIN_WINDOW = 60 * 60_000L

    /** Stricter-or-equal: every enabled schedule is still there, unchanged and enabled. */
    fun schedulesImmediate(old: List<Schedule>, new: List<Schedule>) =
        old.filter { it.enabled }.all { it in new }

    /** True when [new] turns on a schedule that wasn't active before (worth a confirmation). */
    fun addsSchedule(old: List<Schedule>, new: List<Schedule>): Boolean {
        val active = old.filter { it.enabled }
        return new.any { it.enabled && it !in active }
    }

    /** Stricter-or-equal: it was off, or it stays on with a lower-or-equal limit and longer-or-equal lock. */
    fun limitImmediate(old: LockState.Limit, new: LockState.Limit) =
        !old.enabled || (new.enabled && new.limitMinutes <= old.limitMinutes && new.lockMinutes >= old.lockMinutes)

    enum class AdminState { NONE, WAITING, READY }

    fun adminState(requestedAt: Long, now: Long) = when {
        requestedAt <= 0 -> AdminState.NONE
        now < requestedAt + ADMIN_WAIT -> AdminState.WAITING
        now < requestedAt + ADMIN_WAIT + ADMIN_WINDOW -> AdminState.READY
        else -> AdminState.NONE // window missed: start over
    }

    fun adminState(c: Context) = adminState(LockState.adminRequestAt(c), System.currentTimeMillis())

    /** Applies pending loosening changes whose delay has passed. Called before every sync and on app resume. */
    fun applyDue(c: Context) {
        val now = System.currentTimeMillis()
        LockState.pendingSchedules(c)?.let { (list, at) ->
            if (now >= at) {
                LockState.clearPendingSchedules(c)
                LockState.setSchedules(c, list)
            }
        }
        LockState.pendingStrictOffAt(c)?.let { at ->
            if (now >= at) {
                LockState.setPendingStrictOffAt(c, 0)
                LockState.setStrictMode(c, false)
            }
        }
        LockState.pendingLimit(c)?.let { (limit, at) ->
            if (now >= at) {
                LockState.clearPendingLimit(c)
                LockState.setLimit(c, limit)
            }
        }
    }
}
