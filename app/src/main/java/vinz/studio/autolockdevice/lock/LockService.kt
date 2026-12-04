package vinz.studio.autolockdevice.lock

import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.ui.clockAt
import vinz.studio.autolockdevice.ui.countdown.CountdownActivity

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
                Intent.ACTION_USER_PRESENT -> {
                    LockState.lockNow(c)
                    // Launch right away so the countdown is already over the lock screen when it
                    // turns back on, instead of appearing ~1s after SCREEN_ON.
                    showCountdown()
                }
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
                .setName(tr("Lock aktif", "Lock active")).build()
        )
        nm.createNotificationChannel(
            NotificationChannelCompat.Builder(CH_COUNTDOWN, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Countdown").build()
        )
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        // EXPORTED on purpose: below Android 13, AndroidX emulates NOT_EXPORTED with a signature
        // permission, and some ROMs (Huawei EMUI) send USER_PRESENT from SystemUI, which lacks it,
        // so the unlock was never seen. Both actions are protected broadcasts apps can't spoof.
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ongoing = countdownNotification(CH_ONGOING).build()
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

    private fun countdownIntent() = PendingIntent.getActivity(
        this, 0,
        Intent(this, CountdownActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /**
     * Both notifications carry the live countdown: the system auto-groups them and MIUI shows only
     * the high-priority one until it is swiped away, so that one must show the time too.
     * The chronometer counts down to endAt by itself: no per-second updates.
     */
    private fun countdownNotification(channel: String): NotificationCompat.Builder {
        val endAt = LockState.endAt(this)
        return NotificationCompat.Builder(this, channel)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(tr("HP sedang dikunci", "Phone is locked"))
            .setContentText(tr("Bisa dipakai lagi pukul ${clockAt(endAt)}", "Usable again at ${clockAt(endAt)}"))
            .setWhen(endAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setContentIntent(countdownIntent())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // full content on the lock screen
            .setOngoing(true) // can't be swiped away
    }

    private fun showCountdown() {
        val n = countdownNotification(CH_COUNTDOWN)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(countdownIntent(), true)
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

        fun start(c: Context) {
            try {
                ContextCompat.startForegroundService(c, Intent(c, LockService::class.java))
            } catch (_: IllegalStateException) {
                // Android 12+ refuses FGS starts from the background unless exempt (exact alarm,
                // boot, visible app). lockNow() still runs; the next screen-on can't relock though.
            }
        }
    }
}
