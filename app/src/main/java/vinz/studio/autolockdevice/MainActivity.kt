package vinz.studio.autolockdevice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vinz.studio.autolockdevice.limit.ScreenLimit
import vinz.studio.autolockdevice.schedule.Scheduler
import vinz.studio.autolockdevice.ui.App
import vinz.studio.autolockdevice.ui.AppTheme
import vinz.studio.autolockdevice.ui.LaunchScreen
import vinz.studio.autolockdevice.ui.ThemeMode
import vinz.studio.autolockdevice.usage.Archive

class MainActivity : ComponentActivity() {
    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            var mode by remember { mutableStateOf(ThemeMode.load(this)) }
            var showLaunchScreen by remember { mutableStateOf(savedInstanceState == null) }
            if (showLaunchScreen) {
                LaunchedEffect(Unit) {
                    delay(1_000)
                    showLaunchScreen = false
                }
            }
            AppTheme(if (showLaunchScreen) ThemeMode.DARK else mode, window, darkNavigationBar = true) {
                if (showLaunchScreen) {
                    LaunchScreen()
                } else {
                    App(resumeTick.intValue, mode, onThemeChange = { selected ->
                        selected.save(this)
                        mode = selected
                    })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick.intValue++
        // Re-arm alarms: usage access may have just been granted, settings were just restored from
        // Auto Backup, or the ROM skipped MY_PACKAGE_REPLACED after an update (seen on Huawei EMUI).
        Scheduler.sync(this)
        ScreenLimit.sync(this)
        // Reads usage events and writes a file: off the main thread.
        lifecycleScope.launch(Dispatchers.IO) { Archive.sync(this@MainActivity) }
    }
}
