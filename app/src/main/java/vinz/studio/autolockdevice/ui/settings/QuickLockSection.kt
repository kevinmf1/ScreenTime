package vinz.studio.autolockdevice.ui.settings

import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.TileService
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.quick.QuickLockTile
import vinz.studio.autolockdevice.quick.QuickLockWidget
import vinz.studio.autolockdevice.ui.ChoiceChip
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.formatMinutes

private val QUICK_CHOICES = listOf(15, 30, 60)

/** Duration for the Quick Settings tile and widget, plus one-tap "add" buttons where Android offers them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickLockSection() {
    val ctx = deviceContext()
    var minutes by remember(ctx) { mutableIntStateOf(ctx?.let(LockState::quickMinutes) ?: 30) }
    val widgets = ctx?.getSystemService(AppWidgetManager::class.java)
    val canPinTile = Build.VERSION.SDK_INT >= 33
    val canPinWidget = Build.VERSION.SDK_INT >= 26 && widgets?.isRequestPinAppWidgetSupported == true

    Text(
        tr(
            "Kunci HP tanpa membuka aplikasi, lewat tile Quick Settings atau widget di home screen. Selalu ada konfirmasi dulu.",
            "Lock the phone without opening the app, from a Quick Settings tile or a home-screen widget. It always asks first.",
        ),
        style = MaterialTheme.typography.bodySmall,
    )
    Text(tr("Durasi", "Duration"), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QUICK_CHOICES.forEach { m ->
            ChoiceChip(formatMinutes(m.toLong()), minutes == m) {
                minutes = m
                if (ctx != null) {
                    LockState.setQuickMinutes(ctx, m)
                    QuickLockWidget.refresh(ctx)
                    TileService.requestListeningState(ctx, ComponentName(ctx, QuickLockTile::class.java))
                }
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (ctx != null && canPinTile) OutlinedButton(onClick = {
            ctx.getSystemService(StatusBarManager::class.java).requestAddTileService(
                ComponentName(ctx, QuickLockTile::class.java), tr("Kunci HP", "Lock phone"),
                Icon.createWithResource(ctx, android.R.drawable.ic_lock_idle_lock), ctx.mainExecutor,
            ) { }
        }) { Text(tr("Tambah ke Quick Settings", "Add to Quick Settings")) }
        if (ctx != null && widgets != null && canPinWidget) OutlinedButton(onClick = {
            widgets.requestPinAppWidget(ComponentName(ctx, QuickLockWidget::class.java), null, null)
        }) { Text(tr("Tambah widget", "Add widget")) }
    }
    if (ctx != null && (!canPinTile || !canPinWidget)) {
        Text(
            tr(
                "Kalau tombol di atas tidak ada: tarik Quick Settings → ikon pensil untuk menambah tile, atau tekan lama home screen → Widget.",
                "If a button is missing: open Quick Settings → pencil icon to add the tile, or long-press the home screen → Widgets.",
            ),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
