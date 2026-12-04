package vinz.studio.autolockdevice.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.ChoiceChip
import vinz.studio.autolockdevice.ui.formatMinutes
import vinz.studio.autolockdevice.ui.formatUsage
import vinz.studio.autolockdevice.usage.Archive
import vinz.studio.autolockdevice.usage.Progress
import vinz.studio.autolockdevice.usage.Usage

private val GOAL_CHOICES = listOf(60, 120, 180, 240)

/**
 * Goal, streak, today's progress and before/after. [archive] and [today] come from the Statistics
 * screen's background load; this card only does arithmetic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MotivationCard(archive: Map<String, Map<String, Long>>, today: Map<String, Long>) {
    val ctx = deviceContext()
    var goal by remember(ctx) { mutableIntStateOf(ctx?.let(LockState::goalMinutes) ?: 180) }
    val goalMs = goal * 60_000L
    // Our own countdown screen is "screen on" but not use.
    val packageName = ctx?.packageName
    val totals = remember(archive, packageName) { archive.mapValues { (_, u) -> u.filterKeys { it != packageName }.values.sum() } }
    val todayTotal = remember(today, packageName) { today.filterKeys { it != packageName }.values.sum() }
    val now = System.currentTimeMillis()
    val streak = remember(totals, goal) {
        Progress.streak(totals, Archive.key(Usage.dayStart(now, -1)), goalMs, Archive::previousKey)
    }
    val comparison = remember(ctx, totals) {
        val installed = ctx?.let { it.packageManager.getPackageInfo(it.packageName, 0).firstInstallTime }
            ?: Usage.dayStart(now, -10)
        Progress.compare(totals, Archive.key(Usage.dayStart(installed)), Archive.key(Usage.dayStart(now)))
    }

    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$streak", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.padding(start = 12.dp))
                Column {
                    Text(tr("hari berturut-turut", "days in a row"), fontWeight = FontWeight.Bold)
                    Text(
                        tr("di bawah target ${formatMinutes(goal.toLong())}", "under the ${formatMinutes(goal.toLong())} goal"),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                tr("Hari ini: ${formatUsage(todayTotal)} dari ${formatMinutes(goal.toLong())}", "Today: ${formatUsage(todayTotal)} of ${formatMinutes(goal.toLong())}"),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                tr("Tidak termasuk waktu di aplikasi ini (misalnya layar countdown).", "Excludes time in this app (such as the countdown screen)."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (todayTotal.toFloat() / goalMs).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = if (todayTotal > goalMs) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            Text(message(streak, todayTotal > goalMs, comparison), style = MaterialTheme.typography.bodyMedium)

            comparison?.let { c ->
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Text(tr("Sebelum vs sekarang", "Before vs now"), style = MaterialTheme.typography.labelLarge)
                val recent = if (c.afterDays == 1) tr("kemarin", "yesterday")
                else tr("${c.afterDays} hari terakhir", "last ${c.afterDays} days")
                Text(
                    tr(
                        "Sebelum pakai aplikasi: ${formatUsage(c.beforeAvg)}/hari · $recent: ${formatUsage(c.afterAvg)}/hari",
                        "Before the app: ${formatUsage(c.beforeAvg)}/day · $recent: ${formatUsage(c.afterAvg)}/day",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    (if (c.changePercent <= 0) "↓ " else "↑ ") + "${kotlin.math.abs(c.changePercent)}%",
                    fontWeight = FontWeight.Bold,
                    color = if (c.changePercent <= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text(tr("Target harian", "Daily goal"), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GOAL_CHOICES.forEach { m ->
                    ChoiceChip(formatMinutes(m.toLong()), goal == m) {
                        goal = m
                        ctx?.let { LockState.setGoalMinutes(it, m) }
                    }
                }
            }
        }
    }
}

private fun message(streak: Int, overToday: Boolean, c: Progress.Comparison?): String = when {
    overToday -> tr(
        "Hari ini sudah lewat target. Coba kunci HP sebentar, besok mulai lagi.",
        "Today is over the goal. Try a short lock and start fresh tomorrow.",
    )
    streak >= 7 -> tr("Luar biasa, sudah seminggu lebih di bawah target!", "Amazing, over a week under your goal!")
    streak >= 1 -> tr("Pertahankan, hari ini juga masih di bawah target.", "Keep it up, today is still under the goal.")
    c != null && c.changePercent < 0 -> tr(
        "Screen time kamu turun ${-c.changePercent}% dibanding sebelum pakai aplikasi.",
        "Your screen time is down ${-c.changePercent}% since before you used the app.",
    )
    else -> tr("Tetap di bawah target hari ini untuk memulai streak.", "Stay under the goal today to start a streak.")
}
