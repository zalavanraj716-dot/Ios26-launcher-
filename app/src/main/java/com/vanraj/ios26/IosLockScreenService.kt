package com.vanraj.ios26

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import androidx.compose.runtime.mutableIntStateOf

object LockScreenBus {
    val lockTrigger = mutableIntStateOf(0)
    fun armLockScreen() {
        lockTrigger.intValue++
    }
}

class IosLockScreenService : Service() {
    companion object {
        private const val CHANNEL_ID = "ios26_lockscreen_channel"
        private const val NOTIF_ID = 2601

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, IosLockScreenService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, IosLockScreenService::class.java)) }
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == Intent.ACTION_SCREEN_OFF || action == Intent.ACTION_SCREEN_ON) {
                val prefs = LauncherPrefs.load(context)
                if (!prefs.enableRealLockScreen) return
                LockScreenBus.armLockScreen()
                val lockIntent = Intent(context, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
                    putExtra("extra_show_lock", true)
                }
                runCatching { context.startActivity(lockIntent) }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundSafe()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                registerReceiver(screenReceiver, filter)
            }
        }
    }

    private fun startForegroundSafe() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(CHANNEL_ID, "iOS 26 Lock Screen", NotificationManager.IMPORTANCE_MIN).apply {
                setShowBadge(false)
            }
            nm?.createNotificationChannel(ch)
        }
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("iOS 26 Lock Screen Active")
                .setContentText("Shows iOS 26 Lock Screen on screen wake")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setOngoing(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("iOS 26 Lock Screen Active")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setOngoing(true)
                .build()
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= 34) {
                // 0x40000000 == ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                startForeground(NOTIF_ID, notif, 1073741824)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
