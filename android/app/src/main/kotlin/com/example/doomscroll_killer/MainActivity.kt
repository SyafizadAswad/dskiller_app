package com.example.doomscroll_killer

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.EventChannel

class MainActivity : FlutterActivity() {
    private val CHANNEL_NAME = "com.example.doomscroll_killer/accessibility"
    private val EVENT_CHANNEL_NAME = "com.example.doomscroll_killer/accessibility_events"
    private var methodChannel: MethodChannel? = null
    private var eventChannel: EventChannel? = null
    
    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        
        // Set up method channel
        methodChannel = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL_NAME)
        methodChannel?.setMethodCallHandler { call, result ->
            when (call.method) {
                "isAccessibilityServiceEnabled" -> {
                    result.success(isAccessibilityServiceEnabled())
                }
                "openAccessibilitySettings" -> {
                    val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                    result.success(true)
                }
                "updateSettings" -> {
                    // Forward to accessibility service
                    LockInAccessibilityService.updateSettingsFromFlutter(call.arguments as? Map<*, *>)
                    result.success(true)
                }
                "startMonitoring" -> {
                    result.success(true)
                }
                "stopMonitoring" -> {
                    result.success(true)
                }
                else -> {
                    result.notImplemented()
                }
            }
        }
        
        // Set up event channel
        eventChannel = EventChannel(flutterEngine.dartExecutor.binaryMessenger, EVENT_CHANNEL_NAME)
        eventChannel?.setStreamHandler(object : EventChannel.StreamHandler {
            override fun onListen(arguments: Any?, events: EventChannel.EventSink?) {
                LockInAccessibilityService.eventSink = events
            }
            
            override fun onCancel(arguments: Any?) {
                LockInAccessibilityService.eventSink = null
            }
        })
        
        // Handle initial intent if app was launched with block action
        handleIntent(intent)
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }
    
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }
    
    private fun handleIntent(intent: Intent?) {
        val action = intent?.getStringExtra("action")
        if (action == "block") {
            // Send event to Flutter to show block screen
            // Try multiple times with delays to ensure Flutter is ready
            val handler = Handler(Looper.getMainLooper())
            handler.postDelayed({
                LockInAccessibilityService.eventSink?.success("show_block_screen")
            }, 500)
            handler.postDelayed({
                LockInAccessibilityService.eventSink?.success("show_block_screen")
            }, 1500)
            handler.postDelayed({
                LockInAccessibilityService.eventSink?.success("show_block_screen")
            }, 2500)
        }
    }
    
    private fun isAccessibilityServiceEnabled(): Boolean {
        val accessibilityServices = android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        return accessibilityServices?.contains(packageName) == true
    }
}
