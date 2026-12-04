package vinz.studio.autolockdevice.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vinz.studio.autolockdevice.i18n.appLocale
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.usage.Archive

/** Settings section: archive summary, CSV export/import, and what Auto Backup covers. */
@Composable
fun ArchiveSection() {
    val ctx = deviceContext()
    if (ctx == null) {
        ArchiveControls(tr("Arsip contoh: 14 hari", "Sample archive: 14 days"), enabled = false, onExport = {}, onImport = {})
        return
    }
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    var summary by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()

    LaunchedEffect(refresh) {
        summary = withContext(Dispatchers.IO) {
            val days = Archive.load(ctx)
            if (days.isEmpty()) tr("Arsip masih kosong.", "The archive is empty.")
            else {
                val parse = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val show = SimpleDateFormat("d MMM yyyy", appLocale)
                fun fmt(k: String) = show.format(parse.parse(k)!!)
                tr("Arsip: ${fmt(days.firstKey())} – ${fmt(days.lastKey())} (${days.size} hari)", "Archive: ${fmt(days.firstKey())} – ${fmt(days.lastKey())} (${days.size} days)")
            }
        }
    }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val (csv, days) = Archive.exportCsv(ctx)
                    ctx.contentResolver.openOutputStream(uri)!!.use { it.write(csv.toByteArray()) }
                    days
                }
            }
            busy = false
            refresh++
            result.fold({ toast(tr("Berhasil mengekspor $it hari.", "Exported $it days.")) }, { toast(tr("Gagal mengekspor: ${it.message}", "Export failed: ${it.message}")) })
        }
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    // A year of usage is a few hundred KB; refuse anything absurdly large.
                    val bytes = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                    require(bytes.size < 20_000_000) { tr("file terlalu besar", "file too large") }
                    Archive.importCsv(ctx, bytes.decodeToString())
                }
            }
            busy = false
            refresh++
            result.fold(
                { toast(if (it > 0) tr("Berhasil mengimpor $it hari baru.", "Imported $it new days.") else tr("Tidak ada hari baru di file itu.", "No new days in that file.")) },
                { toast(tr("Gagal mengimpor: ${it.message}", "Import failed: ${it.message}")) },
            )
        }
    }

    ArchiveControls(
        summary = summary,
        enabled = !busy,
        onExport = {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(System.currentTimeMillis())
            exporter.launch("screen-time-$today.csv")
        },
        onImport = { importer.launch(arrayOf("*/*")) },
    )
}

@Composable
private fun ArchiveControls(summary: String, enabled: Boolean, onExport: () -> Unit, onImport: () -> Unit) {
    Text(summary, style = MaterialTheme.typography.bodyMedium)
    FlowRow(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(enabled = enabled, onClick = onExport, shape = MaterialTheme.shapes.medium) {
            Text(tr("Ekspor CSV", "Export CSV"))
        }
        OutlinedButton(enabled = enabled, onClick = onImport, shape = MaterialTheme.shapes.medium) {
            Text(tr("Impor CSV", "Import CSV"))
        }
    }
    Text(
        tr("Impor hanya mengisi hari yang belum ada di arsip; data HP ini tetap diutamakan.\n\n", "Import only fills days missing from the archive; this phone's own data always wins.\n\n") +
            tr("Auto Backup: arsip dan pengaturan (jadwal, batas harian, riwayat lock) ikut dicadangkan ke ", "Auto Backup: the archive and settings (schedules, daily limit, lock history) are backed up to ") +
            tr("akun Google kamu dan dipulihkan saat aplikasi dipasang ulang, selama Cadangan Google aktif ", "your Google account and restored when the app is reinstalled, as long as Google Backup is on ") +
            tr("di Setelan HP. Android menjalankannya sendiri, biasanya sekali sehari saat HP mengisi daya dan ", "in the phone's Settings. Android runs it on its own, usually once a day while charging and ") +
            tr("terhubung Wi-Fi.", "on Wi-Fi."),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
