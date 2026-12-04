package vinz.studio.autolockdevice

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import vinz.studio.autolockdevice.commitment.Commitment
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState

class AdminReceiver : DeviceAdminReceiver() {
    /**
     * Called when someone taps "deactivate" in system Settings. By default nothing is blocked: Play
     * requires uninstalling to stay clear. Only with the user's opt-in Strict mode does this start a lock
     * as long as the in-app wait, so going through Settings is never faster than the in-app path.
     * The relock service can only start here if the app is exempt from battery optimisation
     * (Android 12+); otherwise it degrades to a single screen-off.
     */
    override fun onDisableRequested(c: Context, i: Intent): CharSequence {
        if (!LockState.strictMode(c)) {
            return tr("Fitur lock dan jadwal akan berhenti bekerja.", "Locking and schedules will stop working.")
        }
        if (Commitment.adminState(c) != Commitment.AdminState.READY && !LockState.isLocked(c)) {
            LockState.start(c, Commitment.ADMIN_WAIT / 60_000)
        }
        val appName = c.getString(R.string.app_name)
        return tr("Nonaktifkan lewat aplikasi $appName → Pengaturan → Uninstall, lalu tunggu ", "Turn it off from the $appName app → Settings → Uninstall, then wait ") +
            tr("${Commitment.ADMIN_WAIT / 60_000} menit.", "${Commitment.ADMIN_WAIT / 60_000} minutes.")
    }

    override fun onDisabled(c: Context, i: Intent) {
        LockState.setAdminRequestAt(c, 0)
    }
}
