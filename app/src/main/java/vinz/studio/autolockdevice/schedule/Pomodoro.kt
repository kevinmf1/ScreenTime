package vinz.studio.autolockdevice.schedule

/**
 * A focus session: [cycles] lock windows of [focusMinutes], separated by [breakMinutes] of free use,
 * starting at [start]. It is just a fixed list of lock windows, so Scheduler runs it exactly like a
 * schedule (locking, alarms between blocks, surviving restarts and clock changes).
 */
data class Pomodoro(val start: Long, val focusMinutes: Int, val breakMinutes: Int, val cycles: Int) {
    private val period get() = (focusMinutes + breakMinutes) * 60_000L

    /** [start, end) of every focus block. */
    fun windows(): List<Pair<Long, Long>> = (0 until cycles).map { i ->
        val s = start + i * period
        s to s + focusMinutes * 60_000L
    }

    /** When the last focus block ends; the session is over after this. */
    val end: Long get() = start + (cycles - 1) * period + focusMinutes * 60_000L

    fun isRunning(now: Long) = now < end

    /** 1-based number of the focus block running at [now], or null during a break. */
    fun focusNumber(now: Long) = windows().indexOfFirst { (s, e) -> now in s until e }.takeIf { it >= 0 }?.plus(1)

    /** Start of the next focus block after [now] and its 1-based number, or null if none is left. */
    fun nextFocus(now: Long) = windows().withIndex().firstOrNull { it.value.first > now }?.let { it.value.first to it.index + 1 }

    companion object {
        val FOCUS_CHOICES = listOf(15, 25, 45, 50)
        val BREAK_CHOICES = listOf(5, 10, 15)
        val CYCLE_CHOICES = listOf(2, 3, 4, 6)
    }
}
