package vinz.studio.autolockdevice.ui.schedule

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import vinz.studio.autolockdevice.commitment.Commitment
import vinz.studio.autolockdevice.i18n.appLocale
import vinz.studio.autolockdevice.i18n.tr

@Composable
fun DelayDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val at = System.currentTimeMillis() + Commitment.DELAY
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Berlaku 24 jam lagi", "Takes effect in 24 hours")) },
        text = {
            Text(
                tr("Perubahan ini melonggarkan aturan, jadi baru berlaku ", "This change loosens the rules, so it only takes effect on ") +
                    SimpleDateFormat("EEEE, HH:mm", appLocale).format(Date(at)) +
                    tr(". Sampai saat itu aturan sekarang tetap berjalan. Kalau besok masih mau, biarkan saja.", ". Until then the current rules keep running. If you still want it tomorrow, just leave it.")
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, shape = MaterialTheme.shapes.medium) { Text(tr("Jadwalkan perubahan", "Schedule change")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Batal", "Cancel")) } },
    )
}

@Composable
fun PendingBanner(what: String, at: Long, onCancel: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("$what berlaku ", "$what takes effect on ") + SimpleDateFormat("EEEE, HH:mm", appLocale).format(Date(at)) + ".",
                Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
            )
            TextButton(
                onClick = onCancel,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onTertiaryContainer),
            ) { Text(tr("Batalkan", "Cancel")) }
        }
    }
}
