import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../utils/app_constants.dart';
import '../services/preferences_service.dart';
import '../services/accessibility_handler.dart';

class SettingsScreen extends StatefulWidget {
  const SettingsScreen({super.key});

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  bool _isAccessibilityEnabled = false;
  int _timeLimit = AppConstants.defaultTimeLimit;
  bool _extremeMode = false;
  int _extremeDuration = AppConstants.defaultExtremeDuration;
  Map<String, bool> _appEnabledStates = {};

  @override
  void initState() {
    super.initState();
    _loadSettings();
  }

  Future<void> _loadSettings() async {
    await PreferencesService.init();
    
    setState(() {
      _timeLimit = PreferencesService.getTimeLimit();
      _extremeMode = PreferencesService.getExtremeMode();
      _extremeDuration = PreferencesService.getExtremeDuration();
      
      for (var app in AppConstants.doomApps) {
        _appEnabledStates[app.packageName] = 
            PreferencesService.getAppEnabled(app.packageName);
      }
    });

    _checkAccessibilityService();
    // Update settings in accessibility service after loading
    await _updateAccessibilitySettings();
  }

  Future<void> _checkAccessibilityService() async {
    final isEnabled = await AccessibilityHandler.isAccessibilityServiceEnabled();
    setState(() {
      _isAccessibilityEnabled = isEnabled;
    });
  }

  Future<void> _updateAccessibilitySettings() async {
    await AccessibilityHandler.updateSettings();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('LockIn App Settings'),
        backgroundColor: Colors.blue[700],
        foregroundColor: Colors.white,
      ),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          // Accessibility Service Status Card
          Card(
            color: _isAccessibilityEnabled ? Colors.green[50] : Colors.red[50],
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Icon(
                        _isAccessibilityEnabled ? Icons.check_circle : Icons.error,
                        color: _isAccessibilityEnabled ? Colors.green : Colors.red,
                      ),
                      const SizedBox(width: 8),
                      Text(
                        'Accessibility Service',
                        style: TextStyle(
                          fontSize: 18,
                          fontWeight: FontWeight.bold,
                          color: _isAccessibilityEnabled ? Colors.green[900] : Colors.red[900],
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  Text(
                    _isAccessibilityEnabled
                        ? 'Service is enabled and monitoring apps'
                        : 'Service is disabled. Please enable it to use LockIn App.',
                    style: TextStyle(
                      color: _isAccessibilityEnabled ? Colors.green[800] : Colors.red[800],
                    ),
                  ),
                  const SizedBox(height: 12),
                  ElevatedButton(
                    onPressed: () async {
                      await AccessibilityHandler.openAccessibilitySettings();
                      // Check again after a delay
                      Future.delayed(const Duration(seconds: 2), () {
                        _checkAccessibilityService();
                      });
                    },
                    style: ElevatedButton.styleFrom(
                      backgroundColor: Colors.blue[700],
                      foregroundColor: Colors.white,
                    ),
                    child: const Text('Open Accessibility Settings'),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 24),

          // Target Apps Section
          const Text(
            'Target Apps',
            style: TextStyle(
              fontSize: 20,
              fontWeight: FontWeight.bold,
            ),
          ),
          const SizedBox(height: 12),
          Card(
            child: Column(
              children: AppConstants.doomApps.map((app) {
                return SwitchListTile(
                  title: Text(app.displayName),
                  subtitle: Text(
                    app.packageName,
                    style: TextStyle(
                      fontSize: 12,
                      color: Colors.grey[600],
                    ),
                  ),
                  value: _appEnabledStates[app.packageName] ?? false,
                  onChanged: (bool value) async {
                    setState(() {
                      _appEnabledStates[app.packageName] = value;
                    });
                    await PreferencesService.setAppEnabled(app.packageName, value);
                    await _updateAccessibilitySettings();
                  },
                );
              }).toList(),
            ),
          ),
          const SizedBox(height: 24),

          // Time Limit Section
          const Text(
            'Time Limit',
            style: TextStyle(
              fontSize: 20,
              fontWeight: FontWeight.bold,
            ),
          ),
          const SizedBox(height: 12),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    '$_timeLimit ${_timeLimit == 1 ? 'minute' : 'minutes'}',
                    style: const TextStyle(
                      fontSize: 24,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  const SizedBox(height: 8),
                  Slider(
                    value: _timeLimit.toDouble(),
                    min: 1,
                    max: 30,
                    divisions: 29,
                    label: '$_timeLimit minutes',
                    onChanged: (double value) async {
                      setState(() {
                        _timeLimit = value.toInt();
                      });
                      await PreferencesService.setTimeLimit(_timeLimit);
                      await _updateAccessibilitySettings();
                    },
                  ),
                  const Text(
                    'How long you can use a doomscrolling app before it\'s automatically closed.',
                    style: TextStyle(
                      fontSize: 12,
                      color: Colors.grey,
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 24),

          // Extreme Mode Section
          const Text(
            'Extreme Mode',
            style: TextStyle(
              fontSize: 20,
              fontWeight: FontWeight.bold,
            ),
          ),
          const SizedBox(height: 12),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  SwitchListTile(
                    title: const Text(
                      'Enable Extreme Mode',
                      style: TextStyle(
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                    subtitle: const Text(
                      'Block apps immediately upon launch (time limit = 0)',
                    ),
                    value: _extremeMode,
                    onChanged: (bool value) async {
                      setState(() {
                        _extremeMode = value;
                      });
                      await PreferencesService.setExtremeMode(value);
                      await _updateAccessibilitySettings();
                    },
                  ),
                  if (_extremeMode) ...[
                    const SizedBox(height: 16),
                    const Divider(),
                    const SizedBox(height: 16),
                    Text(
                      'Extreme Duration: $_extremeDuration ${_extremeDuration == 1 ? 'minute' : 'minutes'}',
                      style: const TextStyle(
                        fontSize: 18,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                    const SizedBox(height: 8),
                    Slider(
                      value: _extremeDuration.toDouble(),
                      min: 5,
                      max: 120,
                      divisions: 23,
                      label: '$_extremeDuration minutes',
                      onChanged: (double value) async {
                        setState(() {
                          _extremeDuration = value.toInt();
                        });
                        await PreferencesService.setExtremeDuration(_extremeDuration);
                        await _updateAccessibilitySettings();
                      },
                    ),
                    const Text(
                      'How long extreme mode stays active.',
                      style: TextStyle(
                        fontSize: 12,
                        color: Colors.grey,
                      ),
                    ),
                  ],
                ],
              ),
            ),
          ),
          const SizedBox(height: 24),
        ],
      ),
    );
  }
}
