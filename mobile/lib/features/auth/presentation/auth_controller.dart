import 'package:flutter/foundation.dart';
import '../../../core/errors/api_exception.dart';
import '../../../core/network/api_client.dart';
import '../../../core/storage/preferences_service.dart';
import '../data/auth_repository.dart';
import '../domain/auth_models.dart';

enum AuthStatus {
  uninitialized,
  lockedBiometric,
  unauthenticated,
  authenticated,
}

class AuthController extends ChangeNotifier {
  final AuthRepository _authRepository;
  final PreferencesService _preferences;
  final ApiClient _apiClient;
  final BiometricAuthenticator _biometricAuth;

  AuthStatus _status = AuthStatus.uninitialized;
  AuthSession? _session;
  bool _isLoading = false;
  String? _errorMessage;
  bool _sessionExpiredNotice = false;
  bool _biometricSupported = false;
  bool _biometricEnabled = false;

  AuthController({
    required AuthRepository authRepository,
    required PreferencesService preferences,
    required ApiClient apiClient,
    BiometricAuthenticator? biometricAuthenticator,
  })  : _authRepository = authRepository,
        _preferences = preferences,
        _apiClient = apiClient,
        _biometricAuth =
            biometricAuthenticator ?? DeviceBiometricAuthenticator() {
    _apiClient.onSessionExpired = _onApiSessionExpired;
  }

  AuthStatus get status => _status;
  AuthSession? get session => _session;
  bool get isLoading => _isLoading;
  String? get errorMessage => _errorMessage;
  bool get sessionExpiredNotice => _sessionExpiredNotice;
  bool get biometricSupported => _biometricSupported;
  bool get biometricEnabled => _biometricEnabled;

  Future<void> initialize() async {
    _isLoading = true;
    notifyListeners();

    try {
      final savedUrl = await _preferences.getApiBaseUrl();
      _apiClient.updateBaseUrl(savedUrl);

      _biometricSupported = await _biometricAuth.isSupported();
      _biometricEnabled = await _preferences.isBiometricEnabled();

      final hasTokens = await _authRepository.hasStoredSession();
      if (!hasTokens) {
        _status = AuthStatus.unauthenticated;
        return;
      }

      if (_biometricEnabled && _biometricSupported) {
        _status = AuthStatus.lockedBiometric;
        return;
      }

      await _restoreSession();
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> unlockWithBiometrics(String reason) async {
    _errorMessage = null;
    _isLoading = true;
    notifyListeners();

    try {
      final verified = await _biometricAuth.authenticate(reason);
      if (!verified) {
        _errorMessage = 'Biometric authentication cancelled or failed';
        return;
      }
      await _restoreSession();
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> _restoreSession() async {
    try {
      _session = await _authRepository.fetchCurrentSession();
      _status = AuthStatus.authenticated;
      _errorMessage = null;
    } on ApiException catch (e) {
      if (e.isUnauthorized) {
        _session = null;
        _status = AuthStatus.unauthenticated;
        _sessionExpiredNotice = true;
      } else {
        // Transient offline startup with stored tokens stays usable for offline queue/passport
        _status = AuthStatus.authenticated;
        _errorMessage = e.message;
      }
    } catch (_) {
      _session = null;
      _status = AuthStatus.unauthenticated;
    }
  }

  Future<bool> login({
    required String email,
    required String password,
    String? apiBaseUrl,
  }) async {
    _isLoading = true;
    _errorMessage = null;
    _sessionExpiredNotice = false;
    notifyListeners();

    try {
      if (apiBaseUrl != null && apiBaseUrl.trim().isNotEmpty) {
        await _preferences.setApiBaseUrl(apiBaseUrl);
        _apiClient.updateBaseUrl(apiBaseUrl);
      }

      _session = await _authRepository.loginAndPersist(
        email: email,
        password: password,
      );
      _status = AuthStatus.authenticated;
      return true;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      return false;
    } catch (e) {
      _errorMessage = e.toString();
      return false;
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<bool> switchOrganization(String organizationId) async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      _session = await _authRepository.switchOrganization(organizationId);
      return true;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      return false;
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> setBiometricEnabled(bool enabled) async {
    _biometricEnabled = enabled;
    await _preferences.setBiometricEnabled(enabled);
    notifyListeners();
  }

  Future<void> logout() async {
    _isLoading = true;
    notifyListeners();
    try {
      await _authRepository.logout();
    } finally {
      _session = null;
      _errorMessage = null;
      _sessionExpiredNotice = false;
      _status = AuthStatus.unauthenticated;
      _isLoading = false;
      notifyListeners();
    }
  }

  void clearError() {
    _errorMessage = null;
    _sessionExpiredNotice = false;
    notifyListeners();
  }

  void _onApiSessionExpired() {
    _session = null;
    _status = AuthStatus.unauthenticated;
    _sessionExpiredNotice = true;
    notifyListeners();
  }
}
