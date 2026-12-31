class AppConfig {
  /// Default backend URL for Android Emulator (`10.0.2.2` maps to host loopback).
  /// Configurable at runtime from Login or Settings for physical devices / LAN hosts.
  static const String defaultBaseUrl = String.fromEnvironment(
    'MATRIXOVA_API_URL',
    defaultValue: 'http://10.0.2.2:8080/api/v1',
  );

  static const Duration connectTimeout = Duration(seconds: 15);
  static const Duration receiveTimeout = Duration(seconds: 20);
  static const double tabletBreakpoint = 600.0;
}
