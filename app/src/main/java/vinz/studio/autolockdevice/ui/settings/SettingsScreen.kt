package vinz.studio.autolockdevice.ui.settings

import android.app.admin.DevicePolicyManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vinz.studio.autolockdevice.R
import vinz.studio.autolockdevice.commitment.Commitment
import vinz.studio.autolockdevice.device.Brand
import vinz.studio.autolockdevice.device.Perm
import vinz.studio.autolockdevice.device.permissions
import vinz.studio.autolockdevice.device.vendorSteps
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.ChoiceChip
import vinz.studio.autolockdevice.ui.PreviewSurface
import vinz.studio.autolockdevice.ui.ScreenColumn
import vinz.studio.autolockdevice.ui.ScreenHeading
import vinz.studio.autolockdevice.ui.ScreenPreviews
import vinz.studio.autolockdevice.ui.SectionHeading
import vinz.studio.autolockdevice.ui.ThemeMode
import vinz.studio.autolockdevice.ui.deviceContext

@Composable
internal fun SettingsScreen(resumeTick: Int, themeMode: ThemeMode, onThemeChange: (ThemeMode) -> Unit) {
    val ctx = deviceContext()
    var refresh by remember { mutableIntStateOf(0) }
    var sampleAdmin by remember { mutableStateOf(true) }
    var sampleUsage by remember { mutableStateOf(false) }
    val perms = remember(ctx, resumeTick, refresh, sampleAdmin, sampleUsage) {
        ctx?.let(::permissions) ?: listOf(
            Perm("Device Admin", tr("Diperlukan untuk mengunci HP.", "Required to lock the phone."), sampleAdmin, true) {
                sampleAdmin = true
            },
            Perm(tr("Akses penggunaan", "Usage access"), tr("Untuk Statistik dan batas harian.", "For Statistics and the daily limit."), sampleUsage, false) {
                sampleUsage = true
            },
        )
    }
    val scope = rememberCoroutineScope()
    var message by remember(ctx) {
        mutableStateOf(ctx?.let(LockState::message) ?: tr("Istirahat dulu dari HP.", "Take a break from your phone."))
    }
    var confirmRemove by remember { mutableStateOf(false) }
    var strict by remember(ctx, resumeTick) { mutableStateOf(ctx?.let(LockState::strictMode) ?: false) }
    val adminActive = perms.first().granted

    ScreenColumn {
        ScreenHeading(tr("Pengaturan", "Settings"))

        Section(tr("Tampilan", "Appearance"))
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { option ->
                ChoiceChip(
                    label = when (option) {
                        ThemeMode.SYSTEM -> tr("Ikuti sistem", "Follow system")
                        ThemeMode.LIGHT -> tr("Terang", "Light")
                        ThemeMode.DARK -> tr("Gelap", "Dark")
                    },
                    selected = option == themeMode,
                    onClick = { if (option != themeMode) onThemeChange(option) },
                )
            }
        }

        Section(tr("Bahasa", "Language"))
        LanguageSection()

        Section(tr("Izin", "Permissions"))
        OutlinedCard(Modifier.fillMaxWidth()) {
            perms.forEachIndexed { index, p ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Surface(
                        color = if (p.granted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        contentColor = if (p.granted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Icon(
                            if (p.granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            if (p.granted) tr("Diizinkan", "Allowed") else tr("Belum diizinkan", "Permission missing"),
                            Modifier.padding(8.dp).size(18.dp),
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p.title + if (p.required) "" else tr(" (opsional)", " (optional)"), style = MaterialTheme.typography.titleMedium)
                        Text(p.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!p.granted) {
                            OutlinedButton(onClick = p.fix, shape = MaterialTheme.shapes.medium) {
                                Text(tr("Izinkan", "Allow"))
                            }
                        }
                    }
                }
            }
        }

        val brand = remember(ctx) { ctx?.let { Brand.current() } }
        val steps = remember(ctx, brand) { vendorSteps(brand, ctx?.getString(R.string.app_name).orEmpty()) }
        if (ctx != null && brand != null && steps.isNotEmpty()) {
            LaunchedEffect(Unit) { LockState.setVendorSeen(ctx) }
            Section(tr("Khusus HP ${brand.label}", "${brand.label} phones only"))
            Text(
                tr("Status pengaturan ini tidak bisa dibaca aplikasi. Cek manual satu per satu; kalau tombol ", "The app can't read these settings. Check them one by one; if a button ") +
                    tr("membuka halaman info aplikasi, cari pengaturannya dari sana.", "opens the app info page, find the setting from there."),
                style = MaterialTheme.typography.bodySmall,
            )
            steps.forEach { s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.secondary)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(s.title, fontWeight = FontWeight.SemiBold)
                        Text(s.desc, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { s.open(ctx) }, shape = MaterialTheme.shapes.medium) { Text(tr("Buka", "Open")) }
                }
            }
        }

        Section(tr("Tombol cepat", "Quick lock"))
        QuickLockSection()

        Section(tr("Layar countdown", "Countdown screen"))
        OutlinedTextField(
            value = message,
            onValueChange = {
                message = it.take(80)
                ctx?.let { LockState.setMessage(it, message) }
            },
            label = { Text(tr("Pesan yang tampil saat terkunci", "Message shown while locked")) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        )

        Section(tr("Arsip & backup", "Archive & backup"))
        ArchiveSection()

        Section("Uninstall")
        Text(
            tr("Aplikasi ini tidak bisa di-uninstall selama Device Admin aktif. ", "This app can't be uninstalled while Device Admin is active. ") +
                if (strict) {
                    tr("Mode ketat aktif: minta dulu di sini lalu tunggu ${Commitment.ADMIN_WAIT / 60_000} menit. Setelah itu ada waktu ", "Strict mode is on: request it here first, then wait ${Commitment.ADMIN_WAIT / 60_000} minutes. After that you have ") +
                        tr("${Commitment.ADMIN_WINDOW / 60_000} menit untuk menonaktifkan; lewat dari itu harus minta ulang.", "${Commitment.ADMIN_WINDOW / 60_000} minutes to turn it off; after that you need to request again.")
                } else {
                    tr("Nonaktifkan di sini atau lewat Setelan HP, lalu uninstall seperti biasa.", "Turn it off here or in the phone's Settings, then uninstall as usual.")
                },
            style = MaterialTheme.typography.bodySmall,
        )
        AdminRemoval(adminActive, strict) { confirmRemove = true }

        Section(tr("Mode ketat", "Strict mode"))
        StrictModeSection(resumeTick) { strict = it }

        Section(tr("Darurat", "Emergency"))
        Text(
            tr("Kalau lock bermasalah, restart HP ke safe mode: semua aplikasi pihak ketiga, termasuk ini, ", "If the lock misbehaves, restart into safe mode: all third-party apps, including this one, ") +
                tr("tidak berjalan di safe mode.", "don't run in safe mode."),
            style = MaterialTheme.typography.bodySmall,
        )
    }

    if (confirmRemove) AlertDialog(
        onDismissRequest = { confirmRemove = false },
        title = { Text(tr("Nonaktifkan Device Admin?", "Turn off Device Admin?")) },
        text = { Text(tr("Fitur lock tidak akan bekerja sampai diaktifkan lagi.", "Locking won't work until it's turned on again.")) },
        confirmButton = {
            TextButton(onClick = {
                confirmRemove = false
                if (ctx == null) {
                    sampleAdmin = false
                } else {
                    LockState.setAdminRequestAt(ctx, 0)
                    ctx.getSystemService(DevicePolicyManager::class.java).removeActiveAdmin(LockState.admin(ctx))
                    // removal is async; re-read status shortly after
                    scope.launch { delay(500); refresh++ }
                }
            }) { Text(tr("Nonaktifkan", "Turn off")) }
        },
        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text(tr("Batal", "Cancel")) } },
    )
}

@ScreenPreviews
@Composable
private fun SettingsScreenPreview() {
    var mode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    PreviewSurface(mode) { SettingsScreen(0, mode, onThemeChange = { mode = it }) }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(24.dp))
    SectionHeading(title)
    Spacer(Modifier.height(8.dp))
}
