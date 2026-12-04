package vinz.studio.autolockdevice.lock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import vinz.studio.autolockdevice.limit.ScreenLimit
import vinz.studio.autolockdevice.schedule.Scheduler
import vinz.studio.autolockdevice.usage.Archive

/** Boot, app update, clock/timezone change, exact-alarm grant, and the schedule alarm itself. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Scheduler.sync(c)
        ScreenLimit.sync(c)
        Archive.sync(c)
    }
}
