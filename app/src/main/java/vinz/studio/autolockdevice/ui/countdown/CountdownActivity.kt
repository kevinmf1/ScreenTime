package vinz.studio.autolockdevice.ui.countdown

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.AppTheme
import vinz.studio.autolockdevice.ui.Midnight
import vinz.studio.autolockdevice.ui.ThemeMode

class CountdownActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, Midnight.toArgb()),
        )
        val themeMode = ThemeMode.load(this)
        setContent { AppTheme(themeMode, window) { CountdownScreen(onDone = ::finish) } }
        onBackPressedDispatcher.addCallback(this) { /* back does nothing */ }
    }

    // Home/recents while there is no secure keyguard behind us would land on the home screen: lock instead.
    override fun onStop() {
        super.onStop()
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (LockState.isLocked(this) && !keyguard.isKeyguardLocked) LockState.lockNow(this)
    }
}
