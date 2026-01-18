import 'dart:async';
import 'package:flutter/services.dart';
import '../utils/app_constants.dart';
import 'package:shared_preferences/shared_preferences.dart';

class AccessibilityHandler {
  static const MethodChannel _channel = MethodChannel('com.example.doomscroll_killer/accessibility');

  static Future<bool> isAccessibilityServiceEnabled() async {
    try {
      final bool result = await _channel.invokeMethod('isAccessibilityServiceEnabled');
      return result;
    } catch (e) {
      print('Error checking accessibility service: $e');
      return false;
    }
  }

  static Future<void> openAccessibilitySettings() async {
    try {
      await _channel.invokeMethod('openAccessibilitySettings');
    } catch (e) {
      print('Error opening accessibility settings: $e');
    }
  }

  static Future<void> startMonitoring() async {
    try {
      await _channel.invokeMethod('startMonitoring');
    } catch (e) {
      print('Error starting monitoring: $e');
    }
  }

  static Future<void> stopMonitoring() async {
    try {
      await _channel.invokeMethod('stopMonitoring');
    } catch (e) {
      print('Error stopping monitoring: $e');
    }
  }

  static Future<void> updateSettings() async {
    try {
      final prefs = await SharedPreferences.getInstance();
      
      // Get enabled apps
      final enabledApps = <String>[];
      for (var app in AppConstants.doomApps) {
        final isEnabled = prefs.getBool('${AppConstants.keyAppEnabledPrefix}${app.packageName}') ?? false;
        if (isEnabled) {
          enabledApps.add(app.packageName);
        }
      }

      // Get time limit (in seconds)
      final timeLimitMinutes = prefs.getInt(AppConstants.keyTimeLimit) ?? AppConstants.defaultTimeLimit;
      final timeLimitSeconds = timeLimitMinutes * 60;

      // Get extreme mode settings
      final extremeModeEnabled = prefs.getBool(AppConstants.keyExtremeMode) ?? false;
      final extremeDurationMinutes = prefs.getInt(AppConstants.keyExtremeDuration) ?? AppConstants.defaultExtremeDuration;

      await _channel.invokeMethod('updateSettings', {
        'enabledApps': enabledApps,
        'timeLimitSeconds': timeLimitSeconds,
        'extremeModeEnabled': extremeModeEnabled,
        'extremeDurationMinutes': extremeDurationMinutes,
      });
    } catch (e) {
      print('Error updating settings: $e');
    }
  }

  // Stream for receiving app change events from native
  static Stream<String>? get appChangeStream {
    return _appChangeController.stream;
  }

  static final _appChangeController = StreamController<String>.broadcast();

  static void _setupEventChannel() {
    const EventChannel eventChannel = EventChannel('com.example.doomscroll_killer/accessibility_events');
    eventChannel.receiveBroadcastStream().listen(
      (dynamic event) {
        if (event is String) {
          _appChangeController.add(event);
        }
      },
      onError: (error) {
        print('Error in accessibility event stream: $error');
      },
    );
  }

  static void initialize() {
    _setupEventChannel();
  }
}
