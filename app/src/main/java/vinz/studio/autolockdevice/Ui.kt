package vinz.studio.autolockdevice

import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------- shared ----------

private val ID = Locale.forLanguageTag("id-ID")

fun formatClock(ms: Long): String {
    val s = (ms + 999) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
    else "%02d:%02d".format(s / 60, s % 60)
}

fun formatMinutes(m: Long): String {
    val h = m / 60
    val r = m % 60
    return listOfNotNull(if (h > 0) "$h jam" else null, if (r > 0 || h == 0L) "$r menit" else null)
        .joinToString(" ")
}

private fun clockAt(t: Long) = SimpleDateFormat("HH:mm", ID).format(Date(t))

@Composable
fun AppTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

// ---------- permissions ----------

data class Perm(val title: String, val desc: String, val granted: Boolean, val required: Boolean, val fix: () -> Unit)

fun permissions(c: Context): List<Perm> {
    val pkg = Uri.parse("package:${c.packageName}")
    fun open(i: Intent) = c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    val dpm = c.getSystemService(DevicePolicyManager::class.java)
    val list = mutableListOf(
        Perm(
            "Device Admin", "Untuk mengunci layar setiap kali HP dibuka.",
            dpm.isAdminActive(LockState.admin(c)), true,
        ) {
            open(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, LockState.admin(c))
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Dibutuhkan untuk mengunci layar selama timer berjalan.")
            )
        },
        Perm(
            "Notifikasi", "Untuk menampilkan countdown di lock screen.",
            NotificationManagerCompat.from(c).areNotificationsEnabled(), true,
        ) {
            open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName))
        },
    )
    if (Build.VERSION.SDK_INT >= 34) list += Perm(
        "Notifikasi layar penuh", "Supaya countdown muncul otomatis saat layar menyala.",
        c.getSystemService(NotificationManager::class.java).canUseFullScreenIntent(), true,
    ) { open(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)) }
    list += Perm(
        "Baterai tanpa batasan", "Disarankan, supaya lock tidak dimatikan penghemat baterai.",
        c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName), false,
    ) { open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg)) }
    return list
}

// ---------- app shell ----------

private enum class Tab(val label: String, val icon: ImageVector) {
    Home("Beranda", Icons.Filled.Home),
    History("Riwayat", Icons.AutoMirrored.Filled.List),
    Settings("Pengaturan", Icons.Filled.Settings),
}

/** [resumeTick] changes on every onResume so permission status is re-read after returning from Settings. */
@Composable
fun App(resumeTick: Int) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach {
                    NavigationBarItem(
                        selected = tab == it, onClick = { tab = it },
                        icon = { Icon(it.icon, null) }, label = { Text(it.label) },
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                Tab.Home -> HomeScreen(resumeTick, onSetup = { tab = Tab.Settings })
                Tab.History -> HistoryScreen(resumeTick)
                Tab.Settings -> SettingsScreen(resumeTick)
            }
        }
    }
}

// ---------- Beranda ----------

private val PRESETS = listOf(5L, 10L, 15L, 30L, 60L, 120L)

@Composable
private fun HomeScreen(resumeTick: Int, onSetup: () -> Unit) {
    val ctx = LocalContext.current
    val missing = remember(resumeTick) { permissions(ctx).filter { it.required && !it.granted } }
    var minutes by rememberSaveable { mutableLongStateOf(10L) }
    var confirm by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Mau istirahat dari HP berapa lama?", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { minutes = (minutes - 1).coerceAtLeast(1) }) { Text("−", fontSize = 22.sp) }
                    Text(
                        "$minutes", Modifier.width(140.dp), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold,
                    )
                    FilledTonalIconButton(onClick = { minutes = (minutes + 1).coerceAtMost(LockState.MAX_MINUTES.toLong()) }) {
                        Text("+", fontSize = 22.sp)
                    }
                }
                Text(if (minutes < 60) "menit" else "menit · ${formatMinutes(minutes)}", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = minutes.toFloat(), onValueChange = { minutes = it.toLong().coerceAtLeast(1) },
                    valueRange = 1f..LockState.MAX_MINUTES.toFloat(), modifier = Modifier.padding(top = 8.dp),
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PRESETS.forEach { p ->
                        FilterChip(selected = minutes == p, onClick = { minutes = p }, label = { Text(formatMinutes(p)) })
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "HP bisa dipakai lagi sekitar pukul ${clockAt(System.currentTimeMillis() + minutes * 60_000)}",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (missing.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Selesaikan setup dulu", fontWeight = FontWeight.Bold)
                    Text("Belum diizinkan: " + missing.joinToString { it.title })
                    TextButton(onClick = onSetup) { Text("Buka pengaturan izin") }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { confirm = true }, enabled = missing.isEmpty(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Icon(Icons.Filled.Lock, null)
            Spacer(Modifier.width(8.dp))
            Text("Kunci sekarang", fontSize = 18.sp)
        }
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Kunci HP ${formatMinutes(minutes)}?") },
        text = { Text("Selama timer berjalan HP tidak bisa dipakai dan lock tidak bisa dibatalkan.") },
        confirmButton = { Button(onClick = { confirm = false; LockState.start(ctx, minutes) }) { Text("Kunci") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } },
    )
}

// ---------- Riwayat ----------

@Composable
private fun HistoryScreen(resumeTick: Int) {
    val ctx = LocalContext.current
    val history = remember(resumeTick) { LockState.history(ctx).reversed() }
    val weekAgo = System.currentTimeMillis() - 7 * 24 * 3_600_000L
    val dateFmt = remember { SimpleDateFormat("EEE, d MMM yyyy · HH:mm", ID) }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Riwayat", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("Sesi", "${history.size}", Modifier.weight(1f))
            Stat("Total", formatMinutes(history.sumOf { it.minutes }), Modifier.weight(1f))
            Stat("7 hari", formatMinutes(history.filter { it.startAt > weekAgo }.sumOf { it.minutes }), Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        if (history.isEmpty()) {
            Text("Belum ada sesi lock.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LazyColumn {
            items(history) { s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(dateFmt.format(Date(s.startAt)), Modifier.weight(1f))
                    Text(formatMinutes(s.minutes), fontWeight = FontWeight.Bold)
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

// ---------- Pengaturan ----------

@Composable
private fun SettingsScreen(resumeTick: Int) {
    val ctx = LocalContext.current
    val perms = remember(resumeTick) { permissions(ctx) }
    var message by remember { mutableStateOf(LockState.message(ctx)) }
    var confirmRemove by remember { mutableStateOf(false) }
    val adminActive = perms.first().granted

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("Pengaturan", style = MaterialTheme.typography.headlineSmall)

        Section("Izin")
        perms.forEach { p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (p.granted) Icons.Filled.CheckCircle else Icons.Filled.Warning, null,
                    tint = if (p.granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(p.title + if (p.required) "" else " (opsional)", fontWeight = FontWeight.SemiBold)
                    Text(p.desc, style = MaterialTheme.typography.bodySmall)
                }
                if (!p.granted) OutlinedButton(onClick = p.fix) { Text("Izinkan") }
            }
        }

        Section("Layar countdown")
        OutlinedTextField(
            value = message,
            onValueChange = { message = it.take(80); LockState.setMessage(ctx, message) },
            label = { Text("Pesan yang tampil saat terkunci") },
            modifier = Modifier.fillMaxWidth(),
        )

        Section("Uninstall")
        Text(
            "Aplikasi ini tidak bisa di-uninstall selama Device Admin aktif. Nonaktifkan dulu di sini " +
                "(hanya bisa saat tidak sedang lock).",
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedButton(
            onClick = { confirmRemove = true }, enabled = adminActive,
            modifier = Modifier.padding(top = 8.dp),
        ) { Text("Nonaktifkan Device Admin") }

        Section("Darurat")
        Text(
            "Kalau lock bermasalah, restart HP ke safe mode: semua aplikasi pihak ketiga, termasuk ini, " +
                "tidak berjalan di safe mode.",
            style = MaterialTheme.typography.bodySmall,
        )
    }

    if (confirmRemove) AlertDialog(
        onDismissRequest = { confirmRemove = false },
        title = { Text("Nonaktifkan Device Admin?") },
        text = { Text("Fitur lock tidak akan bekerja sampai diaktifkan lagi.") },
        confirmButton = {
            TextButton(onClick = {
                confirmRemove = false
                ctx.getSystemService(DevicePolicyManager::class.java).removeActiveAdmin(LockState.admin(ctx))
            }) { Text("Nonaktifkan") }
        },
        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Batal") } },
    )
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(24.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(8.dp))
}

// ---------- countdown (shown over the lock screen) ----------

@Composable
fun CountdownScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    var left by remember { mutableLongStateOf(LockState.remaining(ctx)) }
    val total = remember { LockState.total(ctx).coerceAtLeast(1) }
    val message = remember { LockState.message(ctx) }

    LaunchedEffect(Unit) {
        while (true) {
            left = LockState.remaining(ctx)
            if (left <= 0) {
                onDone()
                break
            }
            delay(1000)
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(32.dp))
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { left.toFloat() / total },
                    modifier = Modifier.size(260.dp),
                    strokeWidth = 10.dp,
                    trackColor = Color.White.copy(alpha = 0.15f),
                )
                Text(formatClock(left), color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Light)
            }
            Spacer(Modifier.height(32.dp))
            Text(
                message, color = Color.White, fontSize = 20.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Bisa dipakai lagi pukul ${clockAt(System.currentTimeMillis() + left)}",
                color = Color.White.copy(alpha = 0.6f),
            )
        }
    }
}
