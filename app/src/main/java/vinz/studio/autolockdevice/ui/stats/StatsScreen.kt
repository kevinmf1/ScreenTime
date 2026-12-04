package vinz.studio.autolockdevice.ui.stats

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vinz.studio.autolockdevice.R
import vinz.studio.autolockdevice.device.openUsageAccess
import vinz.studio.autolockdevice.i18n.appLocale
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.ui.PreviewSurface
import vinz.studio.autolockdevice.ui.ScreenColumn
import vinz.studio.autolockdevice.ui.ScreenHeading
import vinz.studio.autolockdevice.ui.ScreenPreviews
import vinz.studio.autolockdevice.ui.SectionHeading
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.formatUsage
import vinz.studio.autolockdevice.usage.Archive
import vinz.studio.autolockdevice.usage.Bucket
import vinz.studio.autolockdevice.usage.Periods
import vinz.studio.autolockdevice.usage.Range
import vinz.studio.autolockdevice.usage.Usage
import vinz.studio.autolockdevice.usage.sumUsage

private class AppUsage(val label: String, val ms: Long, val icon: ImageBitmap?)

private fun appUsages(c: Context, day: Map<String, Long>): List<AppUsage> {
    val pm = c.packageManager
    val launcher = Usage.launcherPackage(c)
    return day.entries.filter { it.value >= 60_000 }.sortedByDescending { it.value }.map { (pkg, ms) ->
        try {
            val ai = pm.getApplicationInfo(pkg, 0)
            val name = pm.getApplicationLabel(ai).toString()
            AppUsage(
                if (pkg == launcher) tr("Layar utama ($name)", "Home screen ($name)") else name,
                ms,
                pm.getApplicationIcon(ai).toBitmap(96, 96).asImageBitmap(),
            )
        } catch (_: PackageManager.NameNotFoundException) {
            AppUsage(if (pkg == launcher) tr("Layar utama", "Home screen") else pkg, ms, null) // not visible / uninstalled
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(resumeTick: Int) {
    val ctx = deviceContext()
    val access = remember(ctx, resumeTick) { ctx?.let(Usage::hasAccess) ?: true }
    val sample = remember(ctx) { if (ctx == null) SampleUsage() else null }
    var range by rememberSaveable { mutableStateOf(Range.WEEK) }
    var buckets by remember { mutableStateOf<List<Bucket>?>(null) }
    // Index of the tapped bar, or -1 for the whole period. Week opens on today.
    var selected by rememberSaveable { mutableIntStateOf(6) }
    var apps by remember { mutableStateOf<List<AppUsage>?>(null) }
    // Archive + today's usage for the motivation card (independent of the selected range).
    var progress by remember { mutableStateOf<Pair<Map<String, Map<String, Long>>, Map<String, Long>>?>(null) }

    LaunchedEffect(ctx, resumeTick, access) {
        if (ctx == null || !access) return@LaunchedEffect
        progress = withContext(Dispatchers.Default) {
            Archive.sync(ctx)
            Archive.load(ctx) to Usage.today(ctx)
        }
    }

    LaunchedEffect(ctx, resumeTick, access, range) {
        if (ctx == null || !access) return@LaunchedEffect
        buckets = withContext(Dispatchers.Default) {
            Archive.sync(ctx) // makes sure the last days are archived before reading
            val now = System.currentTimeMillis()
            val system = if (range == Range.YEAR) Archive.systemMonthly(ctx, Archive.monthStart(now, -11), now) else emptyMap()
            Periods.build(range, now, Archive.load(ctx), Usage.today(ctx, now), system)
        }
    }
    LaunchedEffect(ctx, buckets, selected) {
        if (ctx == null) return@LaunchedEffect
        val b = buckets ?: return@LaunchedEffect
        val usage = b.getOrNull(selected)?.usage ?: sumUsage(b.map { it.usage })
        apps = withContext(Dispatchers.Default) { appUsages(ctx, usage) }
    }

    ScreenColumn {
        ScreenHeading(tr("Statistik", "Statistics"))
        Spacer(Modifier.height(16.dp))
        (sample?.let { it.archive to it.today } ?: progress)?.let { (archive, today) ->
            MotivationCard(archive, today)
            Spacer(Modifier.height(16.dp))
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Range.entries.forEachIndexed { i, r ->
                SegmentedButton(
                    selected = range == r,
                    onClick = {
                        if (range != r) {
                            range = r
                            buckets = null
                            selected = if (r == Range.WEEK) 6 else -1
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(i, Range.entries.size, MaterialTheme.shapes.medium),
                    icon = {},
                ) { Text(r.label) }
            }
        }
        Spacer(Modifier.height(16.dp))

        val b = remember(sample, range) {
            sample?.let { Periods.build(range, it.now, it.archive, it.today, emptyMap()) }
        } ?: buckets
        when {
            ctx != null && !access -> Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Column(Modifier.padding(16.dp)) {
                    val appName = ctx.getString(R.string.app_name)
                    Text(tr("Izinkan akses penggunaan", "Allow usage access"), fontWeight = FontWeight.Bold)
                    Text(tr("Dibutuhkan untuk menghitung screen time dan batas harian. Cari $appName lalu aktifkan.", "Needed to measure screen time and the daily limit. Find $appName and turn it on."))
                    TextButton(
                        onClick = { openUsageAccess(ctx) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    ) { Text(tr("Buka pengaturan", "Open settings")) }
                }
            }

            b == null -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))

            else -> {
                val sel = b.getOrNull(selected)
                val shown = if (sel != null) listOf(sel) else b
                val total = shown.sumOf { it.usage.values.sum() }
                val approx = shown.any { it.approx }
                val daysWithData = shown.filter { it.usage.isNotEmpty() }.sumOf { it.days }
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            when {
                                sel == null -> range.title
                                range == Range.YEAR -> SimpleDateFormat("MMMM yyyy", appLocale).format(Date(sel.start))
                                selected == b.lastIndex -> tr("Hari ini", "Today")
                                selected == b.lastIndex - 1 -> tr("Kemarin", "Yesterday")
                                else -> SimpleDateFormat("EEEE, d MMM", appLocale).format(Date(sel.start))
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            (if (approx) "≈ " else "") + formatUsage(total),
                            style = MaterialTheme.typography.displaySmall,
                        )
                        if (daysWithData > 1) {
                            Text(
                                tr("Rata-rata ${formatUsage(total / daysWithData)} per hari", "Average ${formatUsage(total / daysWithData)} per day"),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        BarChart(b, range, selected) { selected = if (selected == it) -1 else it }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr("Ketuk batang untuk rincian, ketuk lagi untuk total ${range.title}.", "Tap a bar for details, tap again for the ${range.title} total.") +
                                if (b.any { it.approx }) tr(" Bulan bertanda ≈ diperkirakan dari ringkasan sistem.", " Months marked ≈ are estimated from system summaries.") else "",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
                SectionHeading(tr("Aplikasi", "Apps"))
                Spacer(Modifier.height(8.dp))
                val list = if (sample == null) apps else {
                    sumUsage(shown.map { it.usage }).entries.sortedByDescending { it.value }
                        .map { (label, ms) -> AppUsage(label, ms, null) }
                }
                when {
                    list == null -> CircularProgressIndicator()
                    list.isEmpty() -> Text(tr("Belum ada data untuk periode ini.", "No data for this period yet."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> list.forEach { AppRow(it, list.first().ms, approx) }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionHeading(tr("Riwayat lock", "Lock history"))
        Spacer(Modifier.height(8.dp))
        LockHistorySection(resumeTick)
    }
}

private class SampleUsage {
    val now = System.currentTimeMillis()
    val archive = (34 downTo 1).associate { Archive.key(Usage.dayStart(now, -it)) to day(it) }
    val today = day(0)

    private fun day(offset: Int) = mapOf(
        tr("Bacaan", "Reading") to (35L + offset * 11 % 70) * 60_000,
        tr("Pesan", "Messages") to (24L + offset * 7 % 50) * 60_000,
        tr("Peta", "Maps") to (8L + offset * 5 % 35) * 60_000,
    )
}

@ScreenPreviews
@Composable
private fun StatsScreenPreview() {
    PreviewSurface { StatsScreen(resumeTick = 0) }
}

@Composable
private fun BarChart(buckets: List<Bucket>, range: Range, selected: Int, onSelect: (Int) -> Unit) {
    val totals = buckets.map { it.usage.values.sum() }
    val max = (totals.maxOrNull() ?: 0).coerceAtLeast(1)
    val fmt = remember(range) {
        SimpleDateFormat(if (range == Range.YEAR) "MMM" else if (range == Range.WEEK) "EEE" else "d", appLocale)
    }
    val fullDate = remember(range) {
        SimpleDateFormat(if (range == Range.YEAR) "MMMM yyyy" else "EEEE, d MMMM", appLocale)
    }
    Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.Bottom) {
        totals.forEachIndexed { i, ms ->
            val date = Date(buckets[i].start)
            val summary = "${fullDate.format(date)}, ${if (buckets[i].approx) "≈ " else ""}${formatUsage(ms)}"
            Column(
                Modifier.weight(1f)
                    .selectable(selected = i == selected, role = Role.Button, onClick = { onSelect(i) })
                    .semantics { contentDescription = summary },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val color = when {
                    i == selected -> MaterialTheme.colorScheme.primary
                    buckets[i].approx -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.outline
                }
                Box(
                    Modifier.fillMaxWidth().height(110.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        Modifier.fillMaxWidth(if (range == Range.MONTH) 0.7f else 0.6f)
                            .height((110f * ms / max).dp.coerceAtLeast(2.dp))
                            .background(color, RoundedCornerShape(if (range == Range.MONTH) 2.dp else 4.dp)),
                    )
                }
                Spacer(Modifier.height(6.dp))
                val steps = when (range) {
                    Range.WEEK -> 1
                    Range.MONTH -> 7
                    Range.YEAR -> 2
                }
                val showLabel = (buckets.lastIndex - i) % steps == 0
                Text(
                    if (showLabel) fmt.format(date) else "",
                    modifier = Modifier.wrapContentWidth(unbounded = true).clearAndSetSemantics {},
                    style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false,
                    fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun AppRow(app: AppUsage, maxMs: Long, approx: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (app.icon != null) Image(app.icon, null, Modifier.size(36.dp))
        else Box(Modifier.size(36.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { app.ms.toFloat() / maxMs },
                modifier = Modifier.fillMaxWidth(),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
        Text((if (approx) "≈ " else "") + formatUsage(app.ms), style = MaterialTheme.typography.bodySmall)
    }
}
