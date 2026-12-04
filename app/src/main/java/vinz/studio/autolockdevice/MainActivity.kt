package vinz.studio.autolockdevice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import vinz.studio.autolockdevice.limit.ScreenLimit
import vinz.studio.autolockdevice.schedule.Scheduler
import vinz.studio.autolockdevice.ui.App
import vinz.studio.autolockdevice.ui.AppTheme
import vinz.studio.autolockdevice.usage.Archive

class MainActivity : ComponentActivity() {
    private val resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent { AppTheme { App(resumeTick.intValue) } }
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
