package vinz.studio.autolockdevice.device

import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.core.app.NotificationManagerCompat
import vinz.studio.autolockdevice.R
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.schedule.Scheduler
import vinz.studio.autolockdevice.usage.Usage

data class Perm(val title: String, val desc: String, val granted: Boolean, val required: Boolean, val fix: () -> Unit)

fun permissions(c: Context): List<Perm> {
    val pkg = Uri.parse("package:${c.packageName}")
    val appName = c.getString(R.string.app_name)
    // c is the Activity (LocalContext). No FLAG_ACTIVITY_NEW_TASK: the device-admin screen
    // refuses to open as a new task and closes itself immediately.
    fun open(i: Intent) = c.startActivity(i)
    val dpm = c.getSystemService(DevicePolicyManager::class.java)
    val list = mutableListOf(
        Perm(
            "Device Admin", tr("Untuk mengunci layar setiap kali HP dibuka.", "Locks the screen every time the phone is unlocked."),
            dpm.isAdminActive(LockState.admin(c)), true,
        ) {
            open(
                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                    .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, LockState.admin(c))
                    .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, tr("Dibutuhkan untuk mengunci layar selama timer berjalan.", "Needed to lock the screen while the timer runs."))
            )
        },
        Perm(
            tr("Notifikasi", "Notifications"), tr("Untuk menampilkan countdown di lock screen.", "Shows the countdown on the lock screen."),
            NotificationManagerCompat.from(c).areNotificationsEnabled(), true,
        ) {
            open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName))
        },
    )
    if (Build.VERSION.SDK_INT >= 34) list += Perm(
        tr("Notifikasi layar penuh", "Full-screen notifications"), tr("Supaya countdown muncul otomatis saat layar menyala.", "So the countdown appears as soon as the screen turns on."),
        // Optional: Play only auto-grants this to alarm/calling apps. Without it locking still works and
        // the countdown stays visible in the notification.
        c.getSystemService(NotificationManager::class.java).canUseFullScreenIntent(), false,
    ) { open(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)) }
    if (Brand.current() == Brand.XIAOMI) {
        // MIUI/HyperOS hides any activity over the lock screen unless this MIUI-only permission is on.
        val allowed = miuiOpAllowed(c, MIUI_OP_SHOW_WHEN_LOCKED)
        list += Perm(
            tr("Tampilkan di layar kunci (MIUI)", "Show on lock screen (MIUI)"),
            tr("Buka Izin lainnya, lalu aktifkan \"Tampilkan di layar kunci\". Tanpa ini countdown tidak muncul.", "Open Other permissions and turn on \"Show on lock screen\". Without it the countdown won't appear."),
            allowed == true, required = allowed != null, // unknown status: show the button, don't block Lock
        ) {
            try {
                open(
                    Intent("miui.intent.action.APP_PERM_EDITOR")
                        .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                        .putExtra("extra_pkgname", c.packageName)
                )
            } catch (_: ActivityNotFoundException) {
                open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg))
            }
        }
    }
    if (Build.VERSION.SDK_INT >= 31) list += Perm(
        tr("Alarm tepat waktu", "Exact alarms"), tr("Dibutuhkan kalau memakai Jadwal, supaya lock mulai tepat waktu.", "Needed for Schedules so locks start on time."),
        Scheduler.canExact(c), false,
    ) { open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg)) }
    list += Perm(
        tr("Akses penggunaan", "Usage access"), tr("Untuk Statistik dan batas screen time harian.", "For Statistics and the daily screen-time limit."),
        Usage.hasAccess(c), false,
    ) { openUsageAccess(c) }
    list += Perm(
        tr("Baterai tanpa batasan", "Unrestricted battery"),
        tr(
            "Pilih $appName dari daftar Semua aplikasi. Buka Izinkan penggunaan di latar belakang, lalu pilih Tidak dibatasi. Jika opsi itu tidak ada, pilih Jangan optimalkan.",
            "Choose $appName from All apps. Open Allow background usage, then choose Unrestricted. If that option is unavailable, choose Don't optimize.",
        ),
        c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName), false,
        // The list screen needs no permission; the direct prompt (REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        // is reserved by Play for apps that Doze breaks outright.
    ) { open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    return list
}

private const val MIUI_OP_SHOW_WHEN_LOCKED = 10020

/** Reads a MIUI-specific app-op via the hidden AppOpsManager.checkOpNoThrow; null if the ROM blocks it. */
private fun miuiOpAllowed(c: Context, op: Int): Boolean? = try {
    val ops = c.getSystemService(AppOpsManager::class.java)
    val check = AppOpsManager::class.java.getMethod(
        "checkOpNoThrow", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, String::class.java,
    )
    check.invoke(ops, op, Process.myUid(), c.packageName) == AppOpsManager.MODE_ALLOWED
} catch (_: Exception) {
    null
}

fun openUsageAccess(c: Context) {
    try {
        // Some ROMs accept the package URI and jump straight to this app's toggle.
        c.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:${c.packageName}")))
    } catch (_: ActivityNotFoundException) {
        c.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }
}
