class AppConstants {
  // Package names for doomscrolling apps
  static const List<DoomApp> doomApps = [
    DoomApp(
      name: 'Twitter/X',
      packageName: 'com.twitter.android',
      displayName: 'Twitter/X',
    ),
    DoomApp(
      name: 'Instagram',
      packageName: 'com.instagram.android',
      displayName: 'Instagram',
    ),
    DoomApp(
      name: 'TikTok',
      packageName: 'com.zhiliaoapp.musically',
      displayName: 'TikTok',
    ),
    DoomApp(
      name: 'Facebook',
      packageName: 'com.facebook.katana',
      displayName: 'Facebook',
    ),
    DoomApp(
      name: 'Facebook Lite',
      packageName: 'com.facebook.lite',
      displayName: 'Facebook Lite',
    ),
    DoomApp(
      name: 'Reddit',
      packageName: 'com.reddit.frontpage',
      displayName: 'Reddit',
    ),
  ];

  // SharedPreferences keys
  static const String keyTimeLimit = 'time_limit_minutes';
  static const String keyExtremeMode = 'extreme_mode_enabled';
  static const String keyExtremeDuration = 'extreme_duration_minutes';
  static const String keyAppEnabledPrefix = 'app_enabled_';
  static const String keyAccessibilityEnabled = 'accessibility_enabled';

  // Default values
  static const int defaultTimeLimit = 5; // minutes
  static const int defaultExtremeDuration = 30; // minutes

  // Deep link scheme
  static const String deepLinkScheme = 'lockinapp';
  static const String deepLinkBlock = 'block';
}

class DoomApp {
  final String name;
  final String packageName;
  final String displayName;

  const DoomApp({
    required this.name,
    required this.packageName,
    required this.displayName,
  });
}
