package vinz.studio.autolockdevice.ui.schedule

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import vinz.studio.autolockdevice.commitment.Commitment
import vinz.studio.autolockdevice.i18n.appLocale
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.schedule.Schedule
import vinz.studio.autolockdevice.schedule.Scheduler
import vinz.studio.autolockdevice.ui.PreviewSurface
import vinz.studio.autolockdevice.ui.ScreenColumn
import vinz.studio.autolockdevice.ui.ScreenHeading
import vinz.studio.autolockdevice.ui.ScreenPreviews
import vinz.studio.autolockdevice.ui.SectionHeading
import vinz.studio.autolockdevice.ui.clockAt
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.formatMinutes

// Monday-first Calendar.DAY_OF_WEEK values with short names in the app language ("Sen" / "Mon").
val DAYS: List<Pair<Int, String>>
    get() {
        val names = DateFormatSymbols(appLocale).shortWeekdays
        return listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
            Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY,
        ).map { it to names[it] }
    }

private val WEEKDAYS = DAYS.take(5).sumOf { 1 shl it.first }

private val WEEKEND = DAYS.drop(5).sumOf { 1 shl it.first }

fun hhmm(m: Int) = "%02d:%02d".format(m / 60, m % 60)

fun daysLabel(mask: Int) = when (mask) {
    Schedule.EVERY_DAY -> tr("Setiap hari", "Every day")
    WEEKDAYS -> tr("Senin–Jumat", "Monday–Friday")
    WEEKEND -> tr("Sabtu & Minggu", "Saturday & Sunday")
    else -> DAYS.filter { mask and (1 shl it.first) != 0 }.joinToString(", ") { it.second }
}

fun durationMinutes(s: Schedule) = ((s.end - s.start + 1440) % 1440).toLong()

@Composable
fun ScheduleScreen(resumeTick: Int) {
    val ctx = deviceContext()
    // Re-read on resume: a pending change may have just been applied.
    var list by remember(ctx, resumeTick) {
        mutableStateOf(ctx?.let(LockState::schedules) ?: listOf(Schedule(22 * 60, 6 * 60, WEEKDAYS)))
    }
    var pending by remember(ctx, resumeTick) { mutableStateOf(ctx?.let(LockState::pendingSchedules)) }
    var delayConfirm by remember { mutableStateOf<List<Schedule>?>(null) }
    var editing by remember { mutableStateOf<Int?>(null) } // index into list, -1 = new
    var confirmStrict by remember { mutableStateOf<List<Schedule>?>(null) }
    val exact = remember(ctx, resumeTick) { ctx?.let(Scheduler::canExact) ?: true }
    val now = remember(resumeTick, list) { System.currentTimeMillis() }

    fun commit(newList: List<Schedule>) {
        list = newList
        ctx?.let { LockState.setSchedules(it, newList) } // locks immediately if a window is running
    }

    fun commitStrict(newList: List<Schedule>) {
        // A stricter change is built on the current list, so it replaces any pending loosening.
        if (pending != null) {
            ctx?.let(LockState::clearPendingSchedules)
            pending = null
        }
        commit(newList)
    }

    fun save(newList: List<Schedule>) {
        // Loosening (delete / disable / edit an active schedule) only applies after 24 hours.
        if (!Commitment.schedulesImmediate(list, newList)) {
            delayConfirm = newList
            return
        }
        // Turning a schedule on is a 24-hour commitment: say so before it happens.
        if (Commitment.addsSchedule(list, newList)) confirmStrict = newList else commitStrict(newList)
    }


    ScreenColumn {
        ScreenHeading(tr("Jadwal", "Schedule"))
        Spacer(Modifier.height(6.dp))
        Text(
            tr("Kunci otomatis saat pemakaian melewati batas, atau pada jam yang sama setiap hari.", "Lock automatically when usage passes a limit, or at the same time every day."),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(24.dp))
        SectionHeading(tr("Jam lock", "Lock times"))
        pending?.let { (_, at) ->
            PendingBanner(tr("Perubahan jadwal", "Schedule change"), at) {
                ctx?.let(LockState::clearPendingSchedules)
                pending = null
            }
        }

        Scheduler.nextStart(list, now)?.let { next ->
            Spacer(Modifier.height(8.dp))
            Text(
                tr("Lock berikutnya: ", "Next lock: ") + SimpleDateFormat("EEEE, HH:mm", appLocale).format(Date(next)),
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (ctx != null && !exact && list.any { it.enabled }) {
            Spacer(Modifier.height(16.dp))
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(tr("Izinkan alarm tepat waktu", "Allow exact alarms"), fontWeight = FontWeight.Bold)
                    Text(tr("Tanpa izin ini jadwal bisa mulai terlambat beberapa menit dan re-lock bisa tidak jalan.", "Without it, schedules can start a few minutes late and re-locking may not work."))
                    TextButton(
                        onClick = {
                            ctx.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
                            )
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    ) { Text(tr("Izinkan", "Allow")) }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (list.isEmpty()) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Text(
                    tr("Belum ada jadwal.", "No schedules yet."),
                    Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        list.forEachIndexed { i, s ->
            val running = Scheduler.activeEnd(listOf(s), now) != null
            val toggleLabel = tr("Aktifkan jadwal", "Enable schedule")
            OutlinedCard(onClick = { editing = i }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(
                    Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${hhmm(s.start)} – ${hhmm(s.end)}", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${daysLabel(s.days)} · ${formatMinutes(durationMinutes(s))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (running && s.enabled) {
                            Text(tr("Sedang berlangsung", "In progress"), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Switch(
                        checked = s.enabled,
                        onCheckedChange = { on -> save(list.toMutableList().also { it[i] = s.copy(enabled = on) }) },
                        modifier = Modifier.semantics { contentDescription = toggleLabel },
                    )
                    IconButton(onClick = { save(list.filterIndexed { j, _ -> j != i }) }) {
                        Icon(Icons.Filled.Delete, tr("Hapus jadwal", "Delete schedule"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { editing = -1 },
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Icon(Icons.Filled.Add, null)
            Spacer(Modifier.width(8.dp))
            Text(tr("Tambah jadwal", "Add schedule"))
        }
        Spacer(Modifier.height(24.dp))
        LimitSection(resumeTick)
    }

    editing?.let { idx ->
        ScheduleEditor(
            initial = list.getOrNull(idx) ?: Schedule(22 * 60, 6 * 60, Schedule.EVERY_DAY),
            onDismiss = { editing = null },
            onSave = { s ->
                editing = null
                save(if (idx < 0) list + s else list.toMutableList().also { it[idx] = s })
            },
        )
    }

    delayConfirm?.let { newList ->
        DelayDialog(
            onDismiss = { delayConfirm = null },
            onConfirm = {
                val at = System.currentTimeMillis() + Commitment.DELAY
                ctx?.let { LockState.setPendingSchedules(it, newList, at) }
                pending = newList to at
                delayConfirm = null
            },
        )
    }

    confirmStrict?.let { newList ->
        val end = Scheduler.activeEnd(newList, System.currentTimeMillis())?.takeIf { it > (ctx?.let(LockState::endAt) ?: 0) }
        AlertDialog(
            onDismissRequest = { confirmStrict = null },
            title = { Text(tr("Aktifkan jadwal?", "Turn on schedule?")) },
            text = {
                Text(
                    tr("Setelah aktif, mematikan, mengubah, atau menghapus jadwal ini baru berlaku 24 jam kemudian. ", "Once on, turning off, changing or deleting this schedule only takes effect 24 hours later. ") +
                        tr("Pastikan jamnya sudah benar.", "Make sure the times are right.") +
                        (end?.let { tr("\n\nJadwal ini sedang berlangsung: HP akan langsung terkunci sampai pukul ${clockAt(it)}.", "\n\nThis schedule is running now: the phone will lock right away until ${clockAt(it)}.") } ?: "")
                )
            },
            confirmButton = {
                Button(
                    onClick = { confirmStrict = null; commitStrict(newList) },
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(if (end != null) tr("Aktifkan & kunci", "Turn on & lock") else tr("Aktifkan", "Turn on"))
                }
            },
            dismissButton = { TextButton(onClick = { confirmStrict = null }) { Text(tr("Batal", "Cancel")) } },
        )
    }
}

@ScreenPreviews
@Composable
private fun ScheduleScreenPreview() {
    PreviewSurface { ScheduleScreen(resumeTick = 0) }
}
