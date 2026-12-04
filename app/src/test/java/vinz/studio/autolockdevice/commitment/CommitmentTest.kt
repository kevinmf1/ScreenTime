package vinz.studio.autolockdevice.commitment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vinz.studio.autolockdevice.commitment.Commitment.AdminState
import vinz.studio.autolockdevice.lock.LockState.Limit
import vinz.studio.autolockdevice.schedule.Schedule

class CommitmentTest {
    private val night = Schedule(22 * 60, 6 * 60, Schedule.EVERY_DAY)
    private val study = Schedule(19 * 60, 21 * 60, Schedule.EVERY_DAY)

    @Test
    fun schedulesStricterAppliesNowLooserWaits() {
        assertTrue(Commitment.schedulesImmediate(listOf(night), listOf(night, study))) // add
        assertTrue(Commitment.schedulesImmediate(listOf(night.copy(enabled = false)), listOf(night))) // enable
        assertTrue(Commitment.schedulesImmediate(listOf(night, study.copy(enabled = false)), listOf(night))) // drop a disabled one
        assertFalse(Commitment.schedulesImmediate(listOf(night), emptyList())) // delete
        assertFalse(Commitment.schedulesImmediate(listOf(night), listOf(night.copy(enabled = false)))) // disable
        assertFalse(Commitment.schedulesImmediate(listOf(night), listOf(night.copy(start = 23 * 60)))) // edit an active one
    }

    @Test
    fun addingOrEnablingAScheduleNeedsConfirmation() {
        assertTrue(Commitment.addsSchedule(emptyList(), listOf(night)))
        assertTrue(Commitment.addsSchedule(listOf(night.copy(enabled = false)), listOf(night)))
        assertFalse(Commitment.addsSchedule(listOf(night), listOf(night))) // nothing new
        assertFalse(Commitment.addsSchedule(listOf(night, study.copy(enabled = false)), listOf(night))) // dropping a disabled one
        assertFalse(Commitment.addsSchedule(emptyList(), listOf(night.copy(enabled = false)))) // adding one switched off
    }

    @Test
    fun limitStricterAppliesNowLooserWaits() {
        val on = Limit(true, 180, 60)
        assertTrue(Commitment.limitImmediate(Limit(false, 180, 60), on)) // turn on
        assertTrue(Commitment.limitImmediate(on, on.copy(limitMinutes = 120))) // lower limit
        assertTrue(Commitment.limitImmediate(on, on.copy(lockMinutes = 120))) // longer lock
        assertFalse(Commitment.limitImmediate(on, on.copy(enabled = false))) // turn off
        assertFalse(Commitment.limitImmediate(on, on.copy(limitMinutes = 240))) // raise limit
        assertFalse(Commitment.limitImmediate(on, on.copy(lockMinutes = 30))) // shorter lock
        assertFalse(Commitment.limitImmediate(on, on.copy(limitMinutes = 120, lockMinutes = 15))) // mixed
    }

    @Test
    fun adminRemovalWaitThenWindowThenExpires() {
        val t = 1_000_000L
        assertEquals(AdminState.NONE, Commitment.adminState(0, t))
        assertEquals(AdminState.WAITING, Commitment.adminState(t, t))
        assertEquals(AdminState.WAITING, Commitment.adminState(t, t + Commitment.ADMIN_WAIT - 1))
        assertEquals(AdminState.READY, Commitment.adminState(t, t + Commitment.ADMIN_WAIT))
        assertEquals(AdminState.READY, Commitment.adminState(t, t + Commitment.ADMIN_WAIT + Commitment.ADMIN_WINDOW - 1))
        assertEquals(AdminState.NONE, Commitment.adminState(t, t + Commitment.ADMIN_WAIT + Commitment.ADMIN_WINDOW))
    }
}
