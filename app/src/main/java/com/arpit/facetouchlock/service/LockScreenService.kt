package com.arpit.facetouchlock.service

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.arpit.facetouchlock.MainActivity
import com.arpit.facetouchlock.data.LockPrefs
import com.arpit.facetouchlock.lock.AppLockActivity
import com.arpit.facetouchlock.lock.LockScreenActivity
import java.util.Collections

class LockScreenService : Service() {

    private lateinit var prefs: LockPrefs
    private val handler = Handler(Looper.getMainLooper())
    private var isScreenInteractive = true
    private var lastPromptedPkg: String? = null
    private var lastPromptMs = 0L

    private val appWatchRunnable = object : Runnable {
        override fun run() {
            if (isScreenInteractive && prefs.appLockEnabled && prefs.lockedAppPackages.isNotEmpty()) {
                checkForegroundApp()
            }
            if (isScreenInteractive) {
                handler.postDelayed(this, 500L)
            }
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    handler.removeCallbacks(appWatchRunnable)
                    unlockedAppsThisSession.clear()
                    lastPromptedPkg = null
                    if (prefs.isLockEnabled) {
                        launchLockScreen(context)
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive = true
                    if (prefs.isLockEnabled && !LockScreenActivity.isCurrentlyVisible) {
                        launchLockScreen(context)
                    }
                    handler.removeCallbacks(appWatchRunnable)
                    handler.postDelayed(appWatchRunnable, 600L)
                }
                Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive = true
                    handler.removeCallbacks(appWatchRunnable)
                    handler.postDelayed(appWatchRunnable, 400L)
                }
            }
        }
    }

    private fun checkForegroundApp() {
        if (LockScreenActivity.isCurrentlyVisible || AppLockActivity.isCurrentlyVisible) return
        if (!hasUsageStatsPermission(this)) return

        val topPkg = queryTopResumedPackage() ?: return
        if (topPkg == packageName) return

        val lockedSet = prefs.lockedAppPackages
        if (!lockedSet.contains(topPkg)) return
        if (unlockedAppsThisSession.contains(topPkg)) return

        val now = System.currentTimeMillis()
        if (topPkg == lastPromptedPkg && now - lastPromptMs < 1200L) return
        lastPromptedPkg = topPkg
        lastPromptMs = now

        val label = try {
            val appInfo = packageManager.getApplicationInfo(topPkg, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            topPkg
        }

        val lockIntent = Intent(this, AppLockActivity::class.java).apply {
            putExtra(AppLockActivity.EXTRA_LOCKED_PACKAGE, topPkg)
            putExtra(AppLockActivity.EXTRA_APP_LABEL, label)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        startActivity(lockIntent)
    }

    private fun queryTopResumedPackage(): String? {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val start = end - 2500L
            val events = usm.queryEvents(start, end)
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    @Suppress("DEPRECATION")
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
                if (isResumed && !event.packageName.isNullOrBlank()) {
                    latestPkg = event.packageName
                }
            }
            latestPkg
        } catch (_: Exception) {
            null
        }
    }

    private fun launchLockScreen(context: Context) {
        val lockIntent = Intent(context, LockScreenActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        context.startActivity(lockIntent)
    }

    override fun onCreate() {
        super.onCreate()
        prefs = LockPrefs(this)
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        isScreenInteractive = pm.isInteractive

        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        if (isScreenInteractive) {
            handler.postDelayed(appWatchRunnable, 500L)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        handler.removeCallbacks(appWatchRunnable)
        if (isScreenInteractive) {
            handler.postDelayed(appWatchRunnable, 500L)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(appWatchRunnable)
        try { unregisterReceiver(screenReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "FaceTouch Lock Active", NotificationManager.IMPORTANCE_MIN).apply {
            description = "Keeps in-display lock screen and app locker armed."
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FaceTouch Lock Active")
            .setContentText("Lock screen & App Locker protection armed")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "facetouch_lock_channel"
        private const val NOTIFICATION_ID = 1042

        private val unlockedAppsThisSession: MutableSet<String> =
            Collections.synchronizedSet(mutableSetOf())

        fun markAppUnlocked(pkg: String) {
            unlockedAppsThisSession.add(pkg)
        }

        fun hasUsageStatsPermission(context: Context): Boolean {
            return try {
                val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
                } else {
                    @Suppress("DEPRECATION")
                    appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
                }
                mode == AppOpsManager.MODE_ALLOWED
            } catch (_: Exception) {
                false
            }
        }

        fun start(context: Context) {
            context.startForegroundService(Intent(context, LockScreenService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LockScreenService::class.java))
        }
    }
}
