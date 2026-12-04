package vinz.studio.autolockdevice.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.schedule.Schedule
import vinz.studio.autolockdevice.ui.ChoiceChip
import vinz.studio.autolockdevice.ui.PreviewSurface
import vinz.studio.autolockdevice.ui.ScreenColumn
import vinz.studio.autolockdevice.ui.ScreenPreviews
import vinz.studio.autolockdevice.ui.formatMinutes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleEditor(initial: Schedule, onDismiss: () -> Unit, onSave: (Schedule) -> Unit) {
    var start by remember { mutableIntStateOf(initial.start) }
    var end by remember { mutableIntStateOf(initial.end) }
    var days by remember { mutableIntStateOf(initial.days) }
    var picking by remember { mutableStateOf<Boolean?>(null) } // true = start, false = end
    val draft = Schedule(start, end, days, initial.enabled)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Jadwal lock", "Lock schedule")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picking = true }, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium) {
                        Text(tr("Mulai\n${hhmm(start)}", "Start\n${hhmm(start)}"))
                    }
                    OutlinedButton(onClick = { picking = false }, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium) {
                        Text(tr("Selesai\n${hhmm(end)}", "End\n${hhmm(end)}"))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (start == end) tr("Jam mulai dan selesai tidak boleh sama.", "Start and end can't be the same.")
                    else tr("Durasi ${formatMinutes(durationMinutes(draft))}", "Duration ${formatMinutes(durationMinutes(draft))}") + if (end < start) tr(" (sampai besok)", " (until tomorrow)") else "",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DAYS.forEach { (dow, label) ->
                        val bit = 1 shl dow
                        ChoiceChip(
                            selected = days and bit != 0,
                            onClick = { days = days xor bit },
                            label = label,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }, enabled = days != 0 && start != end, shape = MaterialTheme.shapes.medium) {
                Text(tr("Simpan", "Save"))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Batal", "Cancel")) } },
    )

    picking?.let { isStart ->
        TimeDialog(
            initial = if (isStart) start else end,
            onDismiss = { picking = null },
            onPick = { m -> if (isStart) start = m else end = m; picking = null },
        )
    }
}

@ScreenPreviews
@Composable
private fun ScheduleEditorPreview() {
    var schedule by remember { mutableStateOf(Schedule(22 * 60, 6 * 60, Schedule.EVERY_DAY)) }
    var editing by remember { mutableStateOf(true) }
    PreviewSurface {
        ScreenColumn {
            Button(onClick = { editing = true }, shape = MaterialTheme.shapes.medium) {
                Text(tr("Edit jadwal", "Edit schedule"))
            }
        }
        if (editing) ScheduleEditor(
            initial = schedule,
            onDismiss = { editing = false },
            onSave = {
                schedule = it
                editing = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val state = rememberTimePickerState(initial / 60, initial % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { TimeInput(state) },
        confirmButton = {
            Button(onClick = { onPick(state.hour * 60 + state.minute) }, shape = MaterialTheme.shapes.medium) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Batal", "Cancel")) } },
    )
}
