package vinz.studio.autolockdevice.quick

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.formatMinutes

/** Quick Settings tile: "Lock 30 min" → confirmation dialog. */
class QuickLockTile : TileService() {
    override fun onStartListening() {
        val tile = qsTile ?: return
        tile.label = tr("Kunci HP", "Lock phone")
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = formatMinutes(LockState.quickMinutes(this).toLong())
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        val intent = Intent(this, QuickLockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
