package vinz.studio.autolockdevice.quick

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import vinz.studio.autolockdevice.MainActivity
import vinz.studio.autolockdevice.device.permissions
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.AppTheme
import vinz.studio.autolockdevice.ui.ThemeMode
import vinz.studio.autolockdevice.ui.formatMinutes

/**
 * Translucent dialog opened by the Quick Settings tile and the home-screen widget. A lock can't be
 * cancelled, so a stray tap must not start one: always confirm. Starting from a visible activity also
 * keeps the foreground-service start allowed on Android 12+.
 */
class QuickLockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (LockState.isLocked(this)) {
            finish()
            return
        }
        val minutes = LockState.quickMinutes(this).toLong()
        val missing = permissions(this).filter { it.required && !it.granted }
        val themeMode = ThemeMode.load(this)
        setContent {
            AppTheme(themeMode) {
                if (missing.isNotEmpty()) {
                    AlertDialog(
                        onDismissRequest = ::finish,
                        title = { Text(tr("Selesaikan setup dulu", "Finish setup first")) },
                        text = { Text(tr("Belum diizinkan: ", "Not allowed yet: ") + missing.joinToString { it.title }) },
                        confirmButton = {
                            Button(onClick = {
                                startActivity(Intent(this, MainActivity::class.java))
                                finish()
                            }, shape = MaterialTheme.shapes.medium) { Text(tr("Buka aplikasi", "Open app")) }
                        },
                        dismissButton = { TextButton(onClick = ::finish) { Text(tr("Batal", "Cancel")) } },
                    )
                } else {
                    AlertDialog(
                        onDismissRequest = ::finish,
                        title = { Text(tr("Kunci HP ${formatMinutes(minutes)}?", "Lock the phone for ${formatMinutes(minutes)}?")) },
                        text = { Text(tr("Selama timer berjalan HP tidak bisa dipakai dan lock tidak bisa dibatalkan.", "While the timer runs the phone can't be used and the lock can't be cancelled.")) },
                        confirmButton = {
                            Button(onClick = {
                                LockState.start(this, minutes)
                                finish()
                            }, shape = MaterialTheme.shapes.medium) { Text(tr("Kunci", "Lock")) }
                        },
                        dismissButton = { TextButton(onClick = ::finish) { Text(tr("Batal", "Cancel")) } },
                    )
                }
            }
        }
    }
}
