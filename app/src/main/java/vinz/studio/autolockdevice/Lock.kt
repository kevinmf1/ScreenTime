package vinz.studio.autolockdevice

import android.app.KeyguardManager
import android.app.PendingIntent
import android.app.Service
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** End time lives in device-protected storage so it is readable right after boot, before the PIN is entered. */
object LockState {
    private fun prefs(c: Context) =
        c.createDeviceProtectedStorageContext().getSharedPreferences("lock", Context.MODE_PRIVATE)

    const val MAX_MINUTES = 8 * 60

    fun endAt(c: Context) = prefs(c).getLong("endAt", 0)
    fun total(c: Context) = prefs(c).getLong("total", 0)
    fun remaining(c: Context) = (endAt(c) - System.currentTimeMillis()).coerceAtLeast(0)
    fun isLocked(c: Context) = remaining(c) > 0

    fun message(c: Context) = prefs(c).getString("message", null) ?: "Istirahat dulu dari HP."
    fun setMessage(c: Context, msg: String) = prefs(c).edit().putString("message", msg).apply()

    data class Session(val startAt: Long, val minutes: Long)

    fun history(c: Context) = decode(prefs(c).getString("history", "")!!)

    fun start(c: Context, minutes: Long) {
        val now = System.currentTimeMillis()
        val history = (history(c) + Session(now, minutes)).takeLast(100)
        prefs(c).edit()
            .putLong("endAt", now + minutes * 60_000)
            .putLong("total", minutes * 60_000)
            .putString("history", encode(history))
            .commit() // sync: must be on disk before the screen goes off
        LockService.start(c)
        lockNow(c)
    }

    fun encode(list: List<Session>) = list.joinToString("\n") { "${it.startAt},${it.minutes}" }
    fun decode(s: String) = s.lines().mapNotNull { line ->
        val (a, b) = line.split(',').takeIf { it.size == 2 } ?: return@mapNotNull null
        Session(a.toLongOrNull() ?: return@mapNotNull null, b.toLongOrNull() ?: return@mapNotNull null)
    }

    fun admin(c: Context) = ComponentName(c, AdminReceiver::class.java)
    fun lockNow(c: Context) {
        val dpm = c.getSystemService(DevicePolicyManager::class.java)
        if (dpm.isAdminActive(admin(c))) dpm.lockNow()
    }
}

class AdminReceiver : DeviceAdminReceiver()

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (LockState.isLocked(c)) LockService.start(c)
    }
}

/**
 * While a lock is active: every unlock is immediately re-locked, and every screen-on
 * pops the countdown over the lock screen (full-screen intent, same trick alarm apps use).
 */
class LockService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val check = Runnable { stopIfDone() }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (stopIfDone()) return
            when (i.action) {
                Intent.ACTION_USER_PRESENT -> LockState.lockNow(c)
                Intent.ACTION_SCREEN_ON -> showCountdown()
            }
        }
    }

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        val nm = NotificationManagerCompat.from(this)
        nm.createNotificationChannel(
            NotificationChannelCompat.Builder(CH_ONGOING, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName("Lock aktif").build()
        )
        nm.createNotificationChannel(
            NotificationChannelCompat.Builder(CH_COUNTDOWN, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Countdown").build()
        )
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ongoing = NotificationCompat.Builder(this, CH_ONGOING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("HP sedang dikunci")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(ID_ONGOING, ongoing, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ID_ONGOING, ongoing)
        }
        if (stopIfDone()) return START_NOT_STICKY
        showCountdown()
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        handler.removeCallbacks(check)
        super.onDestroy()
    }

    // ponytail: Handler time pauses in deep sleep, so the scheduled check can fire late.
    // Every screen-on/unlock re-checks too, which is the only moment the user can notice.
    // Use AlarmManager if the ongoing notification must vanish exactly on time.
    private fun stopIfDone(): Boolean {
        handler.removeCallbacks(check)
        val left = LockState.remaining(this)
        if (left > 0) {
            handler.postDelayed(check, left)
            return false
        }
        NotificationManagerCompat.from(this).cancel(ID_COUNTDOWN)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return true
    }

    private fun showCountdown() {
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, CountdownActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(this, CH_COUNTDOWN)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("HP terkunci")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .build()
        val nm = NotificationManagerCompat.from(this)
        nm.cancel(ID_COUNTDOWN) // re-post so the full-screen intent fires again
        try {
            nm.notify(ID_COUNTDOWN, n)
        } catch (_: SecurityException) {
            // notification permission revoked; re-lock still works
        }
    }

    companion object {
        private const val CH_ONGOING = "ongoing"
        private const val CH_COUNTDOWN = "countdown"
        private const val ID_ONGOING = 1
        private const val ID_COUNTDOWN = 2

        fun start(c: Context) = ContextCompat.startForegroundService(c, Intent(c, LockService::class.java))
    }
}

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
        enableEdgeToEdge()
        setContent { AppTheme(dark = true) { CountdownScreen(onDone = ::finish) } }
        onBackPressedDispatcher.addCallback(this) { /* back does nothing */ }
    }

    // Home/recents while there is no secure keyguard behind us would land on the home screen: lock instead.
    override fun onStop() {
        super.onStop()
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (LockState.isLocked(this) && !keyguard.isKeyguardLocked) LockState.lockNow(this)
    }
}
