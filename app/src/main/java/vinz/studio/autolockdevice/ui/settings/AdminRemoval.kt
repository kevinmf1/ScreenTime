package vinz.studio.autolockdevice.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import vinz.studio.autolockdevice.commitment.Commitment
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.formatClock

/**
 * Without strict mode: a plain button (Play wants uninstalling to stay clear).
 * With strict mode: request → 15-minute countdown → a 60-minute window with the real button.
 */
@Composable
fun AdminRemoval(adminActive: Boolean, strict: Boolean, onDeactivate: () -> Unit) {
    val ctx = deviceContext()
    var requestedAt by remember(ctx) { mutableLongStateOf(ctx?.let(LockState::adminRequestAt) ?: 0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val state = Commitment.adminState(requestedAt, now)
    LaunchedEffect(state) {
        while (state != Commitment.AdminState.NONE) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val locked = ctx?.let(LockState::isLocked) == true
    val cancelRequest = {
        ctx?.let { LockState.setAdminRequestAt(it, 0) }
        requestedAt = 0
    }
    if (!strict) {
        OutlinedButton(
            enabled = adminActive && !locked,
            onClick = onDeactivate,
            modifier = Modifier.padding(top = 8.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(tr("Nonaktifkan Device Admin", "Turn off Device Admin"))
        }
        return
    }

    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        when (state) {
            Commitment.AdminState.NONE -> OutlinedButton(
                enabled = adminActive && !locked,
                onClick = {
                    val t = System.currentTimeMillis()
                    ctx?.let { LockState.setAdminRequestAt(it, t) }
                    requestedAt = t
                    now = t
                },
                shape = MaterialTheme.shapes.medium,
            ) { Text(tr("Minta nonaktifkan Device Admin", "Request to turn off Device Admin")) }

            Commitment.AdminState.WAITING -> {
                Text(
                    tr("Bisa dinonaktifkan dalam ${formatClock(requestedAt + Commitment.ADMIN_WAIT - now)}", "Can be turned off in ${formatClock(requestedAt + Commitment.ADMIN_WAIT - now)}"),
                    Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                )
                TextButton(onClick = cancelRequest) { Text(tr("Batalkan", "Cancel")) }
            }

            Commitment.AdminState.READY -> {
                Button(enabled = adminActive && !locked, onClick = onDeactivate, shape = MaterialTheme.shapes.medium) {
                    Text(tr("Nonaktifkan sekarang", "Turn off now"))
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = cancelRequest) { Text(tr("Batalkan", "Cancel")) }
            }
        }
    }
}
