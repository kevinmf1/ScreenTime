package vinz.studio.autolockdevice.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import vinz.studio.autolockdevice.i18n.appLocale
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.formatMinutes

/** Lock history, embedded at the bottom of the Statistik tab (which owns the scrolling). */
@Composable
fun LockHistorySection(resumeTick: Int) {
    val ctx = LocalContext.current
    val history = remember(resumeTick) { LockState.history(ctx).reversed() }
    val weekAgo = System.currentTimeMillis() - 7 * 24 * 3_600_000L
    val dateFmt = remember { SimpleDateFormat("EEE, d MMM yyyy · HH:mm", appLocale) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Stat(tr("Sesi", "Sessions"), "${history.size}", Modifier.weight(1f))
        Stat("Total", formatMinutes(history.sumOf { it.minutes }), Modifier.weight(1f))
        Stat(tr("7 hari", "7 days"), formatMinutes(history.filter { it.startAt > weekAgo }.sumOf { it.minutes }), Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    if (history.isEmpty()) {
        Text(tr("Belum ada sesi lock.", "No lock sessions yet."), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    history.forEach { s ->
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(dateFmt.format(Date(s.startAt)), Modifier.weight(1f))
            Text(formatMinutes(s.minutes), fontWeight = FontWeight.Bold)
        }
        HorizontalDivider()
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    OutlinedCard(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
