import 'package:shared_preferences/shared_preferences.dart';
import '../utils/app_constants.dart';

class PreferencesService {
  static SharedPreferences? _prefs;

  static Future<void> init() async {
    _prefs = await SharedPreferences.getInstance();
  }

  // Time Limit
  static Future<void> setTimeLimit(int minutes) async {
    await _prefs?.setInt(AppConstants.keyTimeLimit, minutes);
  }

  static int getTimeLimit() {
    return _prefs?.getInt(AppConstants.keyTimeLimit) ?? AppConstants.defaultTimeLimit;
  }

  // Extreme Mode
  static Future<void> setExtremeMode(bool enabled) async {
    await _prefs?.setBool(AppConstants.keyExtremeMode, enabled);
  }

  static bool getExtremeMode() {
    return _prefs?.getBool(AppConstants.keyExtremeMode) ?? false;
  }

  // Extreme Duration
  static Future<void> setExtremeDuration(int minutes) async {
    await _prefs?.setInt(AppConstants.keyExtremeDuration, minutes);
  }

  static int getExtremeDuration() {
    return _prefs?.getInt(AppConstants.keyExtremeDuration) ?? AppConstants.defaultExtremeDuration;
  }

  // App Enabled/Disabled
  static Future<void> setAppEnabled(String packageName, bool enabled) async {
    await _prefs?.setBool('${AppConstants.keyAppEnabledPrefix}$packageName', enabled);
  }

  static bool getAppEnabled(String packageName) {
    return _prefs?.getBool('${AppConstants.keyAppEnabledPrefix}$packageName') ?? false;
  }

  // Accessibility Service Enabled
  static Future<void> setAccessibilityEnabled(bool enabled) async {
    await _prefs?.setBool(AppConstants.keyAccessibilityEnabled, enabled);
  }

  static bool getAccessibilityEnabled() {
    return _prefs?.getBool(AppConstants.keyAccessibilityEnabled) ?? false;
  }
}
