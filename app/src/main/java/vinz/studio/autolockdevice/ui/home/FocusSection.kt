package vinz.studio.autolockdevice.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.schedule.Pomodoro
import vinz.studio.autolockdevice.schedule.Scheduler
import vinz.studio.autolockdevice.ui.ChoiceChip
import vinz.studio.autolockdevice.ui.PreviewSurface
import vinz.studio.autolockdevice.ui.ScreenColumn
import vinz.studio.autolockdevice.ui.ScreenPreviews
import vinz.studio.autolockdevice.ui.SectionHeading
import vinz.studio.autolockdevice.ui.clockAt
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.formatMinutes

/** Focus mode: repeated locks with breaks in between. Like "Lock now", a started session can't be cancelled. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusSection(resumeTick: Int, enabled: Boolean) {
    val ctx = deviceContext()
    var session by remember(ctx, resumeTick) { mutableStateOf(ctx?.let(LockState::pomodoro)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var focus by rememberSaveable { mutableIntStateOf(25) }
    var pause by rememberSaveable { mutableIntStateOf(5) }
    var cycles by rememberSaveable { mutableIntStateOf(4) }
    var confirm by remember { mutableStateOf(false) }
    val exact = remember(ctx, resumeTick) { ctx?.let(Scheduler::canExact) ?: true }
    val running = session?.takeIf { it.isRunning(now) }

    // Breaks are when the user actually sees this screen; keep "next block at" fresh.
    LaunchedEffect(running) {
        while (running != null) {
            delay(10_000)
            now = System.currentTimeMillis()
        }
    }

    SectionHeading(tr("Mode fokus", "Focus mode"))
    Text(
        tr("Kunci berulang: fokus, istirahat sebentar, ulangi.", "Repeating locks: focus, short break, repeat."),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))

    if (running != null) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                val next = running.nextFocus(now)
                Text(
                    if (next != null) tr("Istirahat", "Break") else tr("Sesi fokus terakhir", "Last focus block"),
                    fontWeight = FontWeight.Bold,
                )
                if (next != null) {
                    Text(
                        tr(
                            "Fokus ${next.second} dari ${running.cycles} mulai pukul ${clockAt(next.first)}.",
                            "Focus ${next.second} of ${running.cycles} starts at ${clockAt(next.first)}.",
                        )
                    )
                }
                Text(
                    tr("Sesi selesai pukul ${clockAt(running.end)}.", "Session ends at ${clockAt(running.end)}."),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        return
    }

    Text(tr("Fokus", "Focus"), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pomodoro.FOCUS_CHOICES.forEach { m -> ChoiceChip(formatMinutes(m.toLong()), focus == m) { focus = m } }
    }
    Text(tr("Istirahat", "Break"), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pomodoro.BREAK_CHOICES.forEach { m -> ChoiceChip(formatMinutes(m.toLong()), pause == m) { pause = m } }
    }
    Text(tr("Jumlah sesi", "Sessions"), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pomodoro.CYCLE_CHOICES.forEach { n -> ChoiceChip("${n}×", cycles == n) { cycles = n } }
    }
    val preview = Pomodoro(now, focus, pause, cycles)
    Text(
        tr("Selesai sekitar pukul ${clockAt(preview.end)}", "Ends around ${clockAt(preview.end)}"),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (!exact) {
        Text(
            tr(
                "Izinkan Alarm tepat waktu di Pengaturan, supaya sesi berikutnya mulai tepat setelah istirahat.",
                "Allow Exact alarms in Settings so the next block starts right after each break.",
            ),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
        )
    }
    Spacer(Modifier.height(8.dp))
    // Inverse surface: navy in light mode (matches the duration panel), light in dark mode, so it
    // always contrasts with the background and stays visually secondary to "Lock now".
    Button(
        onClick = { now = System.currentTimeMillis(); confirm = true },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ),
    ) {
        Icon(Icons.Filled.PlayArrow, null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(tr("Mulai fokus", "Start focus"), style = MaterialTheme.typography.labelLarge)
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(tr("Mulai $cycles sesi fokus?", "Start $cycles focus blocks?")) },
        text = {
            Text(
                tr(
                    "HP terkunci ${formatMinutes(focus.toLong())}, lalu bebas ${formatMinutes(pause.toLong())}, diulang $cycles kali " +
                        "sampai sekitar pukul ${clockAt(Pomodoro(System.currentTimeMillis(), focus, pause, cycles).end)}. Sesi tidak bisa dibatalkan.",
                    "The phone locks for ${formatMinutes(focus.toLong())}, then is free for ${formatMinutes(pause.toLong())}, $cycles times " +
                        "until about ${clockAt(Pomodoro(System.currentTimeMillis(), focus, pause, cycles).end)}. The session can't be cancelled.",
                )
            )
        },
        confirmButton = {
            Button(onClick = {
                confirm = false
                session = if (ctx != null) {
                    LockState.startPomodoro(ctx, focus, pause, cycles)
                    LockState.pomodoro(ctx)
                } else {
                    Pomodoro(System.currentTimeMillis() - focus * 60_000L, focus, pause, cycles)
                }
            }, shape = MaterialTheme.shapes.medium) { Text(tr("Mulai", "Start")) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(tr("Batal", "Cancel")) } },
    )
}

@ScreenPreviews
@Composable
private fun FocusSectionPreview() {
    PreviewSurface {
        ScreenColumn { FocusSection(resumeTick = 0, enabled = true) }
    }
}
