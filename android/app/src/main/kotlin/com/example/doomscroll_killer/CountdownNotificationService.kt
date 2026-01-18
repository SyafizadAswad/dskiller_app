package com.example.doomscroll_killer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import android.content.pm.ServiceInfo

class CountdownNotificationService : Service() {
    companion object {
        private const val CHANNEL_ID = "lockin_countdown_channel"
        private const val NOTIFICATION_ID = 1001
        
        private var instance: CountdownNotificationService? = null
        
        fun startCountdown(context: Context, packageName: String, appName: String, timeLimitSeconds: Int) {
            val intent = Intent(context, CountdownNotificationService::class.java).apply {
                putExtra("packageName", packageName)
                putExtra("appName", appName)
                putExtra("timeLimitSeconds", timeLimitSeconds)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
        
        fun stopCountdown(context: Context) {
            val intent = Intent(context, CountdownNotificationService::class.java)
            context.stopService(intent)
        }
        
        fun updateCountdown(remainingSeconds: Int) {
            instance?.updateNotification(remainingSeconds)
        }
    }

    private lateinit var notificationManager: NotificationManager
    private var packageName: String = ""
    private var appName: String = ""
    private var timeLimitSeconds: Int = 0

    override fun onCreate() {
        super.onCreate()
        instance = this
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        packageName = intent?.getStringExtra("packageName") ?: ""
        appName = intent?.getStringExtra("appName") ?: "App"
        timeLimitSeconds = intent?.getIntExtra("timeLimitSeconds", 300) ?: 300
        
        // Always show notification as foreground service to prevent it from being dismissed
        val notification = createNotification(timeLimitSeconds, appName)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_STICKY // Use START_STICKY to keep service running even if killed
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "LockIn Countdown",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows time remaining before app is blocked"
                setShowBadge(false)
                setSound(null, null) // No sound
                enableVibration(false) // No vibration
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(remainingSeconds: Int, appName: String): Notification {
        val minutes = remainingSeconds / 60
        val seconds = remainingSeconds % 60
        val timeText = if (minutes > 0) {
            "${minutes}m ${seconds}s"
        } else {
            "${seconds}s"
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("LockIn: $appName")
            .setContentText("Time remaining: $timeText")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(false)
            .build()
    }

    fun updateNotification(remainingSeconds: Int) {
        val notification = createNotification(remainingSeconds, appName)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
