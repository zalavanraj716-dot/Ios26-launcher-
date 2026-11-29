package com.vanraj.ios26

import android.app.Activity
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.IBinder
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LockNotificationItem(
    val key: String,
    val pkg: String,
    val appName: String,
    val title: String,
    val text: String,
    val timeText: String,
    val postTime: Long,
    val icon: ImageBitmap?,
    val contentIntent: PendingIntent?
)

object LockNotificationStore {
    val notifications = mutableStateListOf<LockNotificationItem>()
    val listenerConnected = mutableStateOf(false)
    var onDismissKey: ((String) -> Unit)? = null

    fun syncFromService(context: Context, active: Array<StatusBarNotification>?) {
        listenerConnected.value = true
        val pm = context.packageManager
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val items = (active ?: emptyArray())
            .filter { sbn ->
                val n = sbn.notification ?: return@filter false
                if (sbn.packageName == context.packageName) return@filter false
                if (sbn.isOngoing || (n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return@filter false
                val ex = n.extras
                val title = ex?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
                val body = (ex?.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex?.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty().trim()
                title.isNotEmpty() || body.isNotEmpty()
            }
            .sortedByDescending { it.postTime }
            .take(6)
            .map { sbn ->
                val n = sbn.notification
                val ex = n.extras
                val title = ex?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
                val body = (ex?.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex?.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty().trim()
                val appName = runCatching {
                    val ai = pm.getApplicationInfo(sbn.packageName, 0)
                    pm.getApplicationLabel(ai).toString()
                }.getOrDefault(sbn.packageName.substringAfterLast('.'))
                val iconBmp = runCatching {
                    val d = pm.getApplicationIcon(sbn.packageName)
                    val bmp = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
                    val cv = Canvas(bmp)
                    d.setBounds(0, 0, 72, 72)
                    d.draw(cv)
                    bmp.asImageBitmap()
                }.getOrNull()
                LockNotificationItem(
                    key = sbn.key,
                    pkg = sbn.packageName,
                    appName = appName,
                    title = if (title.isNotEmpty()) title else appName,
                    text = body,
                    timeText = fmt.format(Date(sbn.postTime)),
                    postTime = sbn.postTime,
                    icon = iconBmp,
                    contentIntent = n.contentIntent
                )
            }

        notifications.clear()
        notifications.addAll(items)
    }

    fun dismiss(key: String) {
        notifications.removeAll { it.key == key }
        onDismissKey?.invoke(key)
    }
}

object LockScreenBus {
    val lockTrigger = mutableIntStateOf(0)
    val unlockTrigger = mutableIntStateOf(0)
    val homeTrigger = mutableIntStateOf(0)
    @Volatile var activityForeground = false

    fun armLockScreen() {
        lockTrigger.intValue++
    }

    fun dismissLockScreen() {
        unlockTrigger.intValue++
    }

    fun goHome() {
        homeTrigger.intValue++
    }
}

/**
 * Unifies this APK's iOS 26 Lock Screen with Samsung One UI's real Keyguard.
 * Swiping up triggers One UI's own password/fingerprint ONCE, then unlocks cleanly
 * so opening any app never re-prompts One UI lock screen!
 */
fun requestSystemUnlock(context: Context, onUnlocked: () -> Unit) {
    val activity = context as? Activity
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    if (activity != null && km != null && km.isKeyguardLocked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        km.requestDismissKeyguard(activity, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() {
                activity.runOnUiThread { onUnlocked() }
            }
            override fun onDismissCancelled() {
                // Keep iOS 26 Lock Screen visible if user cancels One UI password prompt
            }
            override fun onDismissError() {
                activity.runOnUiThread { onUnlocked() }
            }
        })
    } else {
        onUnlocked()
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
            when (action) {
                Intent.ACTION_SCREEN_OFF -> {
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
                    if (!LockScreenBus.activityForeground) {
                        if (!LockScreenBus.activityForeground) {
                        runCatching { context.startActivity(lockIntent) }
                    }
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    LockScreenBus.dismissLockScreen()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundSafe()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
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
                .setContentText("Unified with One UI Password & Fingerprint")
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
