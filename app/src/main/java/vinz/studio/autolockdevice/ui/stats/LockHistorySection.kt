package vinz.studio.autolockdevice.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import vinz.studio.autolockdevice.i18n.appLocale
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.PreviewSurface
import vinz.studio.autolockdevice.ui.ScreenColumn
import vinz.studio.autolockdevice.ui.ScreenPreviews
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.formatMinutes
import vinz.studio.autolockdevice.usage.Usage

private const val COLLAPSED = 10

/** Lock history, embedded at the bottom of the Statistik tab (which owns the scrolling). */
@Composable
fun LockHistorySection(resumeTick: Int) {
    val ctx = deviceContext()
    val history = remember(ctx, resumeTick) {
        ctx?.let { LockState.history(it).reversed() } ?: List(12) { index ->
            LockState.Session(System.currentTimeMillis() - index * 43_200_000L, 15L + index % 3 * 10)
        }
    }
    val weekAgo = System.currentTimeMillis() - 7 * 24 * 3_600_000L
    val dateFmt = remember { SimpleDateFormat("EEE, d MMM yyyy · HH:mm", appLocale) }
    var showAll by rememberSaveable { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Stat(tr("Sesi", "Sessions"), "${history.size}", Modifier.weight(1f))
        Stat("Total", formatMinutes(history.sumOf { it.minutes }), Modifier.weight(1f))
        Stat(tr("7 hari", "7 days"), formatMinutes(history.filter { it.startAt > weekAgo }.sumOf { it.minutes }), Modifier.weight(1f))
    }
    // LockState keeps only the latest sessions, so these totals cover that window, not all time.
    Text(
        tr("Sesi & total dari ${LockState.HISTORY_MAX} sesi terakhir.", "Sessions & total cover the last ${LockState.HISTORY_MAX} sessions."),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(12.dp))
    WeeklyLockChart(history)
    Spacer(Modifier.height(8.dp))
    if (history.isEmpty()) {
        Text(tr("Belum ada sesi lock.", "No lock sessions yet."), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    (if (showAll) history else history.take(COLLAPSED)).forEach { s ->
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(dateFmt.format(Date(s.startAt)), Modifier.weight(1f))
            Text(formatMinutes(s.minutes), fontWeight = FontWeight.Bold)
        }
        HorizontalDivider()
    }
    if (history.size > COLLAPSED) {
        TextButton(onClick = { showAll = !showAll }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showAll) tr("Tampilkan lebih sedikit", "Show less") else tr("Lihat semua (${history.size})", "See all (${history.size})"))
        }
    }
}

@ScreenPreviews
@Composable
private fun LockHistorySectionPreview() {
    PreviewSurface {
        ScreenColumn { LockHistorySection(resumeTick = 0) }
    }
}

/** Minutes locked on each of the last 7 days (a session counts on the day it started). */
@Composable
private fun WeeklyLockChart(history: List<LockState.Session>) {
    val now = System.currentTimeMillis()
    val days = (6 downTo 0).map { back ->
        val start = Usage.dayStart(now, -back)
        val end = Usage.dayStart(now, -back + 1)
        start to history.filter { it.startAt in start until end }.sumOf { it.minutes }
    }
    val max = days.maxOf { it.second }.coerceAtLeast(1)
    val dayFmt = remember { SimpleDateFormat("EEE", appLocale) }
    Text(tr("Menit terkunci, 7 hari terakhir", "Minutes locked, last 7 days"), style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth().height(96.dp), verticalAlignment = Alignment.Bottom) {
        days.forEachIndexed { i, (start, minutes) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (minutes > 0) Text("$minutes", style = MaterialTheme.typography.labelSmall)
                Box(
                    Modifier.fillMaxWidth(0.55f).height((56f * minutes / max).dp.coerceAtLeast(2.dp))
                        .background(
                            if (i == days.lastIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(4.dp),
                        )
                )
                Spacer(Modifier.height(4.dp))
                Text(dayFmt.format(Date(start)), style = MaterialTheme.typography.labelSmall)
            }
        }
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
