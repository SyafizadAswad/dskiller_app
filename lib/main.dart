import 'package:flutter/material.dart';
import 'screens/settings_screen.dart';
import 'screens/block_screen.dart';
import 'services/accessibility_handler.dart';
import 'services/preferences_service.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await PreferencesService.init();
  AccessibilityHandler.initialize();

  runApp(const LockInApp());
}

class LockInApp extends StatefulWidget {
  const LockInApp({super.key});

  @override
  State<LockInApp> createState() => _LockInAppState();
}

class _LockInAppState extends State<LockInApp> with WidgetsBindingObserver {
  final GlobalKey<NavigatorState> navigatorKey = GlobalKey<NavigatorState>();

  bool get _shouldShowBlockScreen => false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _listenToAccessibilityEvents();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      // App resumed - check if we need to show block screen
      // This is handled via the event stream from accessibility service
    }
  }

  void _listenToAccessibilityEvents() {
    AccessibilityHandler.appChangeStream?.listen((event) {
      if (event == 'show_block_screen' || event.startsWith('app_blocked:')) {
        // Show block screen when app is blocked
        // Use multiple attempts to ensure navigation happens
        _showBlockScreen();
      }
    });
  }

  void _showBlockScreen() {
    // Try to show block screen with multiple attempts
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final navigator = navigatorKey.currentState;
      if (navigator != null) {
        navigator.pushAndRemoveUntil(
          MaterialPageRoute(
            builder: (_) => const BlockScreen(),
            settings: const RouteSettings(name: '/block'),
          ),
          (route) => false,
        );
      } else {
        // Navigator not ready, try again
        Future.delayed(const Duration(milliseconds: 500), () {
          _showBlockScreen();
        });
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'LockIn App',
      debugShowCheckedModeBanner: false,
      navigatorKey: navigatorKey,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: Colors.blue),
        useMaterial3: true,
      ),
      home:
          _shouldShowBlockScreen ? const BlockScreen() : const SettingsScreen(),
      routes: {
        '/settings': (context) => const SettingsScreen(),
        '/block': (context) => const BlockScreen(),
      },
    );
  }
}
