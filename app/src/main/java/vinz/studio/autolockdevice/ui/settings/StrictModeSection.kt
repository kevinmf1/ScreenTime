package vinz.studio.autolockdevice.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vinz.studio.autolockdevice.commitment.Commitment
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.schedule.DelayDialog
import vinz.studio.autolockdevice.ui.schedule.PendingBanner

/**
 * Opt-in, off by default: Play requires uninstalling to stay clear, so blocking the system Settings
 * path is only done when the user explicitly asks for it. Like every other rule, turning it on applies
 * now and turning it off waits 24 hours.
 */
@Composable
fun StrictModeSection(resumeTick: Int, onChange: (Boolean) -> Unit) {
    val ctx = deviceContext()
    var on by remember(ctx, resumeTick) { mutableStateOf(ctx?.let(LockState::strictMode) ?: false) }
    var pendingAt by remember(ctx, resumeTick) { mutableStateOf(ctx?.let(LockState::pendingStrictOffAt)) }
    var confirmOn by remember { mutableStateOf(false) }
    var confirmOff by remember { mutableStateOf(false) }
    val minutes = Commitment.ADMIN_WAIT / 60_000

    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                tr(
                    "Kalau aktif, mencoba menonaktifkan Device Admin lewat Setelan HP akan mengunci HP $minutes menit. " +
                        "Tanpa mode ini, Device Admin selalu bisa dinonaktifkan langsung dari Setelan HP.",
                    "When on, trying to turn off Device Admin from the phone's Settings locks the phone for $minutes minutes. " +
                        "Without it, Device Admin can always be turned off directly from the phone's Settings.",
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(
            checked = on,
            onCheckedChange = { if (it) confirmOn = true else if (pendingAt == null) confirmOff = true },
            modifier = Modifier.padding(start = 8.dp),
        )
    }
    pendingAt?.let { at ->
        PendingBanner(tr("Mematikan mode ketat", "Turning off strict mode"), at) {
            ctx?.let { LockState.setPendingStrictOffAt(it, 0) }
            pendingAt = null
        }
    }

    if (confirmOn) AlertDialog(
        onDismissRequest = { confirmOn = false },
        title = { Text(tr("Aktifkan mode ketat?", "Turn on strict mode?")) },
        text = {
            Text(
                tr(
                    "Menonaktifkan Device Admin lewat Setelan HP akan mengunci HP $minutes menit, jadi cara tercepat " +
                        "tetap lewat aplikasi ini (minta, lalu tunggu $minutes menit). Mematikan mode ketat baru berlaku 24 jam kemudian.",
                    "Turning off Device Admin from the phone's Settings will lock the phone for $minutes minutes, so the fastest " +
                        "way stays through this app (request, then wait $minutes minutes). Turning strict mode off only takes effect 24 hours later.",
                )
            )
        },
        confirmButton = {
            Button(onClick = {
                confirmOn = false
                if (ctx != null) {
                    LockState.setStrictMode(ctx, true)
                    LockState.setPendingStrictOffAt(ctx, 0)
                }
                on = true
                pendingAt = null
                onChange(true)
            }) { Text(tr("Aktifkan", "Turn on")) }
        },
        dismissButton = { TextButton(onClick = { confirmOn = false }) { Text(tr("Batal", "Cancel")) } },
    )

    if (confirmOff) DelayDialog(
        onDismiss = { confirmOff = false },
        onConfirm = {
            val at = System.currentTimeMillis() + Commitment.DELAY
            ctx?.let { LockState.setPendingStrictOffAt(it, at) }
            pendingAt = at
            confirmOff = false
        },
    )
}
