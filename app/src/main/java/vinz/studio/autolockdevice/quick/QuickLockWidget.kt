package vinz.studio.autolockdevice.quick

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import vinz.studio.autolockdevice.R
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.formatMinutes

/** Home-screen widget: one button, "Lock 30 min" → confirmation dialog. */
class QuickLockWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, views(c))
    }

    companion object {
        private fun views(c: Context) = RemoteViews(c.packageName, R.layout.widget_quick_lock).apply {
            setTextViewText(
                R.id.widget_label,
                tr("Kunci ${formatMinutes(LockState.quickMinutes(c).toLong())}", "Lock ${formatMinutes(LockState.quickMinutes(c).toLong())}"),
            )
            val open = Intent(c, QuickLockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE))
        }

        /** Re-renders every placed widget, e.g. after the quick duration or the language changed. */
        fun refresh(c: Context) {
            val manager = AppWidgetManager.getInstance(c)
            val ids = manager.getAppWidgetIds(ComponentName(c, QuickLockWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, views(c))
        }
    }
}
