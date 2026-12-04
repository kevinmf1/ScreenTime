package vinz.studio.autolockdevice.device

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import vinz.studio.autolockdevice.i18n.tr

/**
 * Brand-specific settings that stock Android doesn't have. Their state can't be read by the app,
 * so they are shown as a manual checklist and never block the Lock button.
 *
 * ponytail: component names come from community lists (dontkillmyapp.com, AutoStarter) and are
 * unverified on real Samsung/Oppo/Vivo/Huawei devices. They change between OS versions, which is
 * why each step tries several and falls back to the app-info page.
 */
enum class Brand(val label: String) {
    SAMSUNG("Samsung"), XIAOMI("Xiaomi / Poco / Redmi"), OPPO("Oppo / Realme / OnePlus"),
    VIVO("Vivo / iQOO"), HUAWEI("Huawei / Honor");

    companion object {
        fun of(manufacturer: String): Brand? = when (manufacturer.trim().lowercase()) {
            "samsung" -> SAMSUNG
            "xiaomi", "redmi", "poco" -> XIAOMI
            "oppo", "realme", "oneplus" -> OPPO
            "vivo", "iqoo" -> VIVO
            "huawei", "honor" -> HUAWEI
            else -> null
        }

        fun current() = of(Build.MANUFACTURER)
    }
}

class VendorStep(val title: String, val desc: String, private val intents: (Context) -> List<Intent>) {
    /** Opens the first target that exists; always ends on the app-info page as a last resort. */
    fun open(c: Context) {
        val appInfo = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}"))
        for (i in intents(c) + appInfo) {
            try {
                c.startActivity(i)
                return
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) { // vendor activity exists but isn't exported
            }
        }
    }
}

private fun component(pkg: String, cls: String) = Intent().setComponent(ComponentName(pkg, cls))

private fun appInfoOnly(): (Context) -> List<Intent> = { emptyList() }

fun vendorSteps(brand: Brand?): List<VendorStep> = when (brand) {
    Brand.SAMSUNG -> listOf(
        VendorStep(
            tr("Baterai: Tidak dibatasi", "Battery: Unrestricted"),
            tr("Info aplikasi → Baterai → pilih \"Tidak dibatasi\" (Unrestricted).", "App info → Battery → choose \"Unrestricted\"."),
            appInfoOnly(),
        ),
        VendorStep(
            tr("Keluarkan dari Aplikasi tidur", "Remove from Sleeping apps"),
            tr("Pengaturan → Baterai → Batas penggunaan latar belakang → \"Aplikasi tidak pernah tidur\" → tambahkan Auto Lock Device.", "Settings → Battery → Background usage limits → \"Never sleeping apps\" → add Auto Lock Device."),
        ) {
            listOf(
                component("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                component("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
                component("com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity"),
            )
        },
    )

    Brand.XIAOMI -> listOf(
        VendorStep(
            "Autostart",
            tr("Aktifkan Autostart supaya lock tetap jalan setelah HP restart.", "Turn on Autostart so the lock keeps working after a restart."),
        ) {
            listOf(component("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"))
        },
        VendorStep(
            tr("Pop-up saat di latar belakang", "Background pop-ups"),
            tr("Izin lainnya → aktifkan \"Tampilkan jendela pop-up saat berjalan di latar belakang\".", "Other permissions → turn on \"Display pop-up windows while running in the background\"."),
        ) { c ->
            listOf(
                Intent("miui.intent.action.APP_PERM_EDITOR")
                    .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                    .putExtra("extra_pkgname", c.packageName)
            )
        },
    )

    Brand.OPPO -> listOf(
        VendorStep(
            tr("Izinkan mulai otomatis", "Allow auto-launch"),
            tr("Aktifkan Auto-launch / Mulai otomatis untuk Auto Lock Device.", "Turn on Auto-launch for Auto Lock Device."),
        ) {
            listOf(
                component("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                component("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                component("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
                component("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"),
            )
        },
        VendorStep(
            tr("Tampilkan di layar kunci", "Show on lock screen"),
            tr("Info aplikasi → Izin → aktifkan \"Tampilkan di layar kunci\" dan \"Jendela mengambang\" kalau ada.", "App info → Permissions → turn on \"Show on lock screen\" and \"Floating windows\" if present."),
        ) {
            listOf(component("com.coloros.safecenter", "com.coloros.safecenter.permission.floatwindow.FloatWindowListActivity"))
        },
        VendorStep(
            tr("Aktivitas latar belakang", "Background activity"),
            tr("Info aplikasi → Penggunaan baterai → aktifkan \"Izinkan aktivitas latar belakang\".", "App info → Battery usage → turn on \"Allow background activity\"."),
            appInfoOnly(),
        ),
    )

    Brand.VIVO -> listOf(
        VendorStep(
            tr("Tampilkan di layar kunci", "Show on lock screen"),
            tr("Izin → aktifkan \"Tampilkan di layar kunci\" dan \"Pop-up di latar belakang\".", "Permissions → turn on \"Show on lock screen\" and \"Background pop-ups\"."),
        ) { c ->
            listOf(
                component("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity")
                    .putExtra("packagename", c.packageName),
            )
        },
        VendorStep(
            tr("Mulai otomatis", "Autostart"),
            tr("Aktifkan Autostart / Mulai otomatis untuk Auto Lock Device.", "Turn on Autostart for Auto Lock Device."),
        ) {
            listOf(
                component("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
                component("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
                component("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            )
        },
    )

    Brand.HUAWEI -> listOf(
        VendorStep(
            tr("Peluncuran aplikasi", "App launch"),
            tr("Matikan \"Kelola otomatis\" untuk Auto Lock Device, lalu aktifkan semua pilihan (mulai otomatis, mulai sekunder, berjalan di latar belakang).", "Turn off \"Manage automatically\" for Auto Lock Device, then enable every option (auto-launch, secondary launch, run in background)."),
        ) {
            listOf(
                component("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                component("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"),
                component("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            )
        },
    )

    null -> emptyList()
}
