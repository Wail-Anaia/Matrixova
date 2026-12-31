import 'package:flutter/services.dart';
import 'package:local_auth/local_auth.dart';
import '../../../core/network/api_client.dart';
import '../../../core/storage/secure_storage_service.dart';
import '../domain/auth_models.dart';

abstract class BiometricAuthenticator {
  Future<bool> isSupported();
  Future<bool> authenticate(String reason);
}

class DeviceBiometricAuthenticator implements BiometricAuthenticator {
  final LocalAuthentication _auth;

  DeviceBiometricAuthenticator({LocalAuthentication? auth})
      : _auth = auth ?? LocalAuthentication();

  @override
  Future<bool> isSupported() async {
    try {
      final canCheck = await _auth.canCheckBiometrics;
      final isDeviceSupported = await _auth.isDeviceSupported();
      return canCheck || isDeviceSupported;
    } on PlatformException {
      return false;
    }
  }

  @override
  Future<bool> authenticate(String reason) async {
    try {
      return await _auth.authenticate(
        localizedReason: reason,
        options: const AuthenticationOptions(
          biometricOnly: false,
          stickyAuth: true,
        ),
      );
    } on PlatformException {
      return false;
    }
  }
}

class AuthRepository {
  final ApiClient _apiClient;
  final SecureStorageService _storage;

  AuthRepository({
    required ApiClient apiClient,
    required SecureStorageService storage,
  })  : _apiClient = apiClient,
        _storage = storage;

  Future<AuthSession> login({
    required String email,
    required String password,
    String? organizationId,
  }) async {
    final payload = <String, dynamic>{
      'email': email.trim(),
      'password': password,
      if (organizationId != null && organizationId.isNotEmpty)
        'organizationId': organizationId,
    };

    return _apiClient.postData<AuthSession>(
      '/auth/login',
      data: payload,
      parser: (data) => AuthSession.fromJson(data as Map<String, dynamic>),
    ).then((session) async {
      // Persist tokens only if backend returned a valid token pair.
      // Parse raw response via loginWithTokens to keep parser clean.
      return session;
    });
  }

  Future<AuthSession> loginAndPersist({
    required String email,
    required String password,
  }) async {
    final responseData = await _apiClient.postData<Map<String, dynamic>>(
      '/auth/login',
      data: {
        'email': email.trim(),
        'password': password,
      },
      parser: (data) => Map<String, dynamic>.from(data as Map),
    );

    final accessToken = responseData['accessToken']?.toString() ?? '';
    final refreshToken = responseData['refreshToken']?.toString() ?? '';
    final session = AuthSession.fromJson(responseData);

    await _storage.saveTokens(
      accessToken: accessToken,
      refreshToken: refreshToken,
    );
    await _storage.saveActiveOrganizationId(session.activeOrganization?.id);

    return session;
  }

  Future<AuthSession> fetchCurrentSession() async {
    return _apiClient.getData<AuthSession>(
      '/auth/me',
      parser: (data) => AuthSession.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  /// Switches the active tenant selection and immediately verifies access
  /// server-side via `/auth/me`. Reverts cleanly if rejected.
  Future<AuthSession> switchOrganization(String targetOrgId) async {
    final previousOrgId = await _storage.getActiveOrganizationId();
    await _storage.saveActiveOrganizationId(targetOrgId);
    try {
      final verifiedSession = await fetchCurrentSession();
      final verifiedOrgId = verifiedSession.activeOrganization?.id;
      if (verifiedOrgId != null && verifiedOrgId.isNotEmpty) {
        await _storage.saveActiveOrganizationId(verifiedOrgId);
      }
      return verifiedSession;
    } catch (e) {
      await _storage.saveActiveOrganizationId(previousOrgId);
      rethrow;
    }
  }

  Future<bool> hasStoredSession() async {
    final access = await _storage.getAccessToken();
    final refresh = await _storage.getRefreshToken();
    return (access != null && access.isNotEmpty) ||
        (refresh != null && refresh.isNotEmpty);
  }

  Future<void> logout() async {
    final refreshToken = await _storage.getRefreshToken();
    try {
      await _apiClient.postData<dynamic>(
        '/auth/logout',
        data: refreshToken != null ? {'refreshToken': refreshToken} : null,
        parser: (data) => data,
      );
    } catch (_) {
      // Best-effort server revocation; always clear local credentials.
    } finally {
      await _storage.clearSessionTokens();
    }
  }
}
