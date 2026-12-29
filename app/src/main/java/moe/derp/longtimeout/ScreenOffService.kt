package moe.derp.longtimeout

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat

/** A maximum screen-on timer, NOT a global inactivity detector. */
class ScreenOffService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var started = false
    private val expire = Runnable {
        if (Enforcement.enabled(this) && Enforcement.authorized(this) &&
            getSystemService(PowerManager::class.java).isInteractive) {
            try {
                getSystemService(DevicePolicyManager::class.java).lockNow()
                android.util.Log.i("ScreenTimeoutPlus", "Screen-on deadline reached; lockNow requested")
            } catch (_: SecurityException) { Enforcement.stop(this) }
        }
    }

    private val screenReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> handler.removeCallbacks(expire)
                Intent.ACTION_SCREEN_ON -> arm()
            }
        }
    }

    private val timeoutObserver = object : android.database.ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) { arm() }
    }

    override fun onCreate() {
        super.onCreate()
        contentResolver.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_OFF_TIMEOUT), false, timeoutObserver)
        androidx.core.content.ContextCompat.registerReceiver(this, screenReceiver,
            android.content.IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "moe.derp.longtimeout.STOP_ENFORCEMENT") {
            handler.removeCallbacksAndMessages(null)
            Enforcement.stop(this)
            androidx.core.app.ServiceCompat.stopForeground(this, androidx.core.app.ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Enforcement.enabled(this) || !Enforcement.authorized(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel("enforcement", getString(R.string.enforce_title), NotificationManager.IMPORTANCE_LOW))
        }
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop = PendingIntent.getService(this, 1,
            Enforcement.serviceIntent(this).setAction("moe.derp.longtimeout.STOP_ENFORCEMENT"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(this, "enforcement")
            .setSmallIcon(R.drawable.ic_timeout).setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.enforce_notification))
            .setContentIntent(open).setOngoing(true)
            .addAction(0, getString(R.string.stop_enforcement), stop).build()
        startForeground(1, notification)
        if (!started) {
            started = true
            arm()
        }
        return START_STICKY
    }

    private fun arm() {
        handler.removeCallbacks(expire)
        if (getSystemService(PowerManager::class.java).isInteractive) {
            val duration = Settings.System.getLong(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000L)
                .coerceIn(1_000L, TimeoutValue.MAX_MILLIS)
            handler.postDelayed(expire, duration)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        unregisterReceiver(screenReceiver)
        contentResolver.unregisterContentObserver(timeoutObserver)
        super.onDestroy()
    }
}
