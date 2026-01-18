package com.example.doomscroll_killer

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.os.Handler
import android.os.Looper
import android.content.pm.PackageManager
import io.flutter.plugin.common.EventChannel
import java.util.concurrent.ConcurrentHashMap
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build

class LockInAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceContext = this
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Doomscroll Timer"
            val descriptionText = "Shows countdown for app usage"
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: return
            
            // Don't monitor our own app
            if (packageName == "com.example.doomscroll_killer") {
                return
            }
            
            val previousPackage = currentForegroundPackage
            currentForegroundPackage = packageName
            
            // If user switched away from a monitored app, pause its timer
            if (previousPackage != null && previousPackage != packageName) {
                if (enabledApps.contains(previousPackage)) {
                    val timerInfo = activeTimers[previousPackage]
                    timerInfo?.let {
                        it.isPaused = true
                        it.pausedTime = System.currentTimeMillis()
                        // Stop countdown notification
                        CountdownNotificationService.stopCountdown(applicationContext)
                    }
                }
            }
            
            // Check if app is in enabled list
            if (enabledApps.contains(packageName)) {
                // Check if extreme mode is active
                if (extremeModeEnabled && System.currentTimeMillis() < extremeModeEndTime) {
                    // In extreme mode, block immediately
                    blockApp(packageName)
                    return
                } else {
                    // Normal mode: handle app opened
                    handleDoomAppOpened(packageName)
                }
            } else {
                // App is not being monitored, cancel any existing timer for this package
                if (activeTimers.containsKey(packageName)) {
                    LockInAccessibilityService.cancelTimer(packageName)
                }
            }
        }
    }

    private fun handleDoomAppOpened(packageName: String) {
        // If timer already exists, resume it if paused, or check if time is up
        if (activeTimers.containsKey(packageName)) {
            val timerInfo = activeTimers[packageName]!!
            
            // Resume if paused
            if (timerInfo.isPaused) {
                val pausedDuration = System.currentTimeMillis() - timerInfo.pausedTime
                timerInfo.startTime += pausedDuration
                timerInfo.isPaused = false
            }
            
            val elapsedSeconds = ((System.currentTimeMillis() - timerInfo.startTime) / 1000).toInt()
            val remainingSeconds = maxOf(0, timerInfo.timeLimitSeconds - elapsedSeconds)
            
            if (remainingSeconds <= 0) {
                // Time already up, block
                blockApp(packageName)
                return
            }
            
            // Restart countdown notification with correct remaining time
            val appName = LockInAccessibilityService.getAppName(packageName)
            CountdownNotificationService.startCountdown(
                applicationContext,
                packageName,
                appName,
                remainingSeconds
            )
            // Resume countdown updates if not already running
            timerInfo.countdownRunnable?.let {
                timerInfo.countdownHandler?.removeCallbacks(it)
                timerInfo.countdownHandler?.post(it)
            }
            return
        }
        
        // No existing timer - create a new one
        // Cancel any existing timer first (safety check)
        LockInAccessibilityService.cancelTimer(packageName)
        
        // Get app name
        val appName = LockInAccessibilityService.getAppName(packageName)
        
        // Start countdown notification
        CountdownNotificationService.startCountdown(
            applicationContext,
            packageName,
            appName,
            timeLimitSeconds
        )
        
        // Create new timer
        val timerInfo = TimerInfo(
            packageName = packageName,
            startTime = System.currentTimeMillis(),
            timeLimitSeconds = timeLimitSeconds
        )
        
        // Create countdown handler
        val countdownHandler = Handler(Looper.getMainLooper())
        
        val countdownRunnable = object : Runnable {
            override fun run() {
                // Update notification if timer exists
                if (activeTimers.containsKey(packageName)) {
                    val timer = activeTimers[packageName]!!
                    val elapsedSeconds = ((System.currentTimeMillis() - timer.startTime) / 1000).toInt()
                    val remainingSeconds = maxOf(0, timer.timeLimitSeconds - elapsedSeconds)
                    
                    if (remainingSeconds > 0) {
                        CountdownNotificationService.updateCountdown(remainingSeconds)
                        countdownHandler.postDelayed(this, 1000)
                    } else {
                        // Time's up - will be handled by main timer
                    }
                }
            }
        }
        
        timerInfo.countdownHandler = countdownHandler
        timerInfo.countdownRunnable = countdownRunnable
        
        // Start countdown updates
        countdownHandler.post(countdownRunnable)
        
        val timer = Runnable {
            // Time limit exceeded, block the app
            // Only block if this app is still in foreground and timer still exists
            if (currentForegroundPackage == packageName && activeTimers.containsKey(packageName)) {
                blockApp(packageName)
            } else {
                // Timer expired but app is no longer in foreground, just clean up
                cancelTimer(packageName)
            }
        }
        
        timerInfo.timer = timer
        activeTimers[packageName] = timerInfo
        
        // Schedule timer
        handler.postDelayed(timer, timeLimitSeconds * 1000L)
        
        // Notify Flutter
        eventSink?.success("app_opened:$packageName")
    }

        fun cancelTimer(packageName: String) {
            val timerInfo = activeTimers[packageName]
            timerInfo?.timer?.let {
                handler.removeCallbacks(it)
            }
            timerInfo?.countdownRunnable?.let {
                timerInfo.countdownHandler?.removeCallbacks(it)
            }
            activeTimers.remove(packageName)
            
            // Stop countdown notification
            CountdownNotificationService.stopCountdown(serviceContext!!)
        }

    private fun blockApp(packageName: String) {
        // Cancel timer first (this stops countdown notification too)
        LockInAccessibilityService.cancelTimer(packageName)
        
        // Use performGlobalAction to go home - this is the correct way from accessibility service
        performGlobalAction(GLOBAL_ACTION_HOME)
        
        // Launch LockIn App's block screen after a delay to ensure home screen is shown
        handler.postDelayed({
            val intent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("action", "block")
                putExtra("packageName", packageName)
            }
            startActivity(intent)
            
            // Notify Flutter after a delay to ensure app is launched
            handler.postDelayed({
                eventSink?.success("app_blocked:$packageName")
                eventSink?.success("show_block_screen")
            }, 1000)
        }, 500)
    }

        fun getAppName(packageName: String): String {
            val context = serviceContext!!
            return try {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(packageName, 0)
                pm.getApplicationLabel(appInfo).toString()
            } catch (e: Exception) {
                packageName
            }
        }

    override fun onInterrupt() {
        // Service interrupted
    }

    companion object {
        var eventSink: EventChannel.EventSink? = null
        
        private const val CHANNEL_ID = "doomscroll_timer"
        private const val NOTIFICATION_ID = 1
        
        private val activeTimers = ConcurrentHashMap<String, TimerInfo>()
        private val handler = Handler(Looper.getMainLooper())
        private var currentForegroundPackage: String? = null
        
        private var enabledApps = mutableSetOf<String>()
        private var timeLimitSeconds = 300 // 5 minutes default
        private var extremeModeEnabled = false
        private var extremeModeEndTime = 0L
        
        private var serviceContext: Context? = null
        
        data class TimerInfo(
            val packageName: String,
            var startTime: Long,
            var timeLimitSeconds: Int,
            var timer: Runnable? = null,
            var countdownHandler: Handler? = null,
            var countdownRunnable: Runnable? = null,
            var pausedTime: Long = 0,
            var isPaused: Boolean = false
        )
        
        fun updateSettingsFromFlutter(args: Map<*, *>?) {
            val newEnabledApps = (args?.get("enabledApps") as? List<*>)?.map { it.toString() }?.toMutableSet() ?: mutableSetOf()
            val newTimeLimitSeconds = (args?.get("timeLimitSeconds") as? Number)?.toInt() ?: 300
            val newExtremeModeEnabled = args?.get("extremeModeEnabled") as? Boolean ?: false
            val extremeDurationMinutes = (args?.get("extremeDurationMinutes") as? Number)?.toInt() ?: 30
            
            // Cancel timers for apps that are no longer enabled
            val appsToCancel = activeTimers.keys.filter { !newEnabledApps.contains(it) }
            appsToCancel.forEach { packageName ->
                val timerInfo = activeTimers[packageName]
                timerInfo?.timer?.let {
                    handler.removeCallbacks(it)
                }
                timerInfo?.countdownRunnable?.let {
                    timerInfo.countdownHandler?.removeCallbacks(it)
                }
                activeTimers.remove(packageName)
            }
            
            // Update settings
            enabledApps = newEnabledApps
            timeLimitSeconds = newTimeLimitSeconds
            extremeModeEnabled = newExtremeModeEnabled
            
            if (extremeModeEnabled) {
                extremeModeEndTime = System.currentTimeMillis() + (extremeDurationMinutes * 60 * 1000L)
            } else {
                extremeModeEndTime = 0L
            }
            
            // Update existing timers with new time limit
            for ((packageName, timerInfo) in activeTimers) {
                if (enabledApps.contains(packageName)) {
                    val elapsedSeconds = ((System.currentTimeMillis() - timerInfo.startTime) / 1000).toInt()
                    val remainingSeconds = timeLimitSeconds - elapsedSeconds
                    if (remainingSeconds > 0) {
                        // Reschedule timer
                        handler.removeCallbacks(timerInfo.timer!!)
                        val newTimer = Runnable {
                            cancelTimer(packageName)
                        }
                        timerInfo.timer = newTimer
                        timerInfo.timeLimitSeconds = timeLimitSeconds
                        handler.postDelayed(newTimer, remainingSeconds * 1000L)
                    } else {
                        // Time already up - remove timer
                        cancelTimer(packageName)
                    }
                }
            }
        }
        
        fun cancelTimer(packageName: String) {
            val timerInfo = activeTimers[packageName]
            timerInfo?.timer?.let {
                handler.removeCallbacks(it)
            }
            timerInfo?.countdownRunnable?.let {
                timerInfo.countdownHandler?.removeCallbacks(it)
            }
            activeTimers.remove(packageName)
            
            // Stop countdown notification
            CountdownNotificationService.stopCountdown(serviceContext!!)
        }
        
        fun getAppName(packageName: String): String {
            val context = serviceContext!!
            return try {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(packageName, 0)
                pm.getApplicationLabel(appInfo).toString()
            } catch (e: Exception) {
                packageName
            }
        }
    }
}
