import 'package:shared_preferences/shared_preferences.dart';
import '../config/app_config.dart';

/// Stores non-sensitive UI preferences only. Tokens and QR credentials MUST
/// remain in [SecureStorageService].
class PreferencesService {
  static const String _keyLocale = 'matrixova_locale';
  static const String _keyBranchId = 'matrixova_active_branch_id';
  static const String _keyBiometricEnabled = 'matrixova_biometric_enabled';
  static const String _keyApiBaseUrl = 'matrixova_api_base_url';

  SharedPreferences? _prefs;

  Future<SharedPreferences> _instance() async {
    return _prefs ??= await SharedPreferences.getInstance();
  }

  Future<String> getLocaleCode() async {
    final prefs = await _instance();
    return prefs.getString(_keyLocale) ?? 'en';
  }

  Future<void> setLocaleCode(String code) async {
    final prefs = await _instance();
    await prefs.setString(_keyLocale, code);
  }

  Future<String?> getActiveBranchId() async {
    final prefs = await _instance();
    return prefs.getString(_keyBranchId);
  }

  Future<void> setActiveBranchId(String? branchId) async {
    final prefs = await _instance();
    if (branchId == null || branchId.isEmpty) {
      await prefs.remove(_keyBranchId);
    } else {
      await prefs.setString(_keyBranchId, branchId);
    }
  }

  Future<bool> isBiometricEnabled() async {
    final prefs = await _instance();
    return prefs.getBool(_keyBiometricEnabled) ?? false;
  }

  Future<void> setBiometricEnabled(bool enabled) async {
    final prefs = await _instance();
    await prefs.setBool(_keyBiometricEnabled, enabled);
  }

  Future<String> getApiBaseUrl() async {
    final prefs = await _instance();
    return prefs.getString(_keyApiBaseUrl) ?? AppConfig.defaultBaseUrl;
  }

  Future<void> setApiBaseUrl(String baseUrl) async {
    final prefs = await _instance();
    await prefs.setString(_keyApiBaseUrl, baseUrl.trim());
  }
}
