import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Minimal encrypted key-value abstraction so tests can inject an in-memory
/// implementation without platform channels.
abstract class SecureKeyValueStore {
  Future<void> write({required String key, required String? value});
  Future<String?> read({required String key});
  Future<void> delete({required String key});
  Future<void> deleteAll();
}

class FlutterSecureKeyValueStore implements SecureKeyValueStore {
  final FlutterSecureStorage _delegate;

  FlutterSecureKeyValueStore({FlutterSecureStorage? storage})
      : _delegate = storage ??
            const FlutterSecureStorage(
              aOptions: AndroidOptions(encryptedSharedPreferences: true),
            );

  @override
  Future<void> write({required String key, required String? value}) =>
      _delegate.write(key: key, value: value);

  @override
  Future<String?> read({required String key}) => _delegate.read(key: key);

  @override
  Future<void> delete({required String key}) => _delegate.delete(key: key);

  @override
  Future<void> deleteAll() => _delegate.deleteAll();
}

class SecureStorageService {
  static const String _keyAccessToken = 'matrixova_access_token';
  static const String _keyRefreshToken = 'matrixova_refresh_token';
  static const String _keyActiveOrgId = 'matrixova_active_org_id';
  static const String _keyOfflineQueue = 'matrixova_offline_attendance_queue';
  static const String _keyCachedPassport = 'matrixova_cached_passport';

  final SecureKeyValueStore _store;

  SecureStorageService({SecureKeyValueStore? store, FlutterSecureStorage? storage})
      : _store = store ?? FlutterSecureKeyValueStore(storage: storage);

  Future<void> saveTokens({
    required String accessToken,
    required String refreshToken,
  }) async {
    await _store.write(key: _keyAccessToken, value: accessToken);
    await _store.write(key: _keyRefreshToken, value: refreshToken);
  }

  Future<String?> getAccessToken() => _store.read(key: _keyAccessToken);
  Future<String?> getRefreshToken() => _store.read(key: _keyRefreshToken);

  Future<void> saveActiveOrganizationId(String? orgId) async {
    if (orgId == null || orgId.isEmpty) {
      await _store.delete(key: _keyActiveOrgId);
    } else {
      await _store.write(key: _keyActiveOrgId, value: orgId);
    }
  }

  Future<String?> getActiveOrganizationId() => _store.read(key: _keyActiveOrgId);

  Future<void> saveOfflineQueueJson(String jsonPayload) =>
      _store.write(key: _keyOfflineQueue, value: jsonPayload);

  Future<String?> getOfflineQueueJson() => _store.read(key: _keyOfflineQueue);

  Future<void> saveCachedPassportJson(String jsonPayload) =>
      _store.write(key: _keyCachedPassport, value: jsonPayload);

  Future<String?> getCachedPassportJson() => _store.read(key: _keyCachedPassport);

  Future<void> clearSessionTokens() async {
    await _store.delete(key: _keyAccessToken);
    await _store.delete(key: _keyRefreshToken);
    await _store.delete(key: _keyActiveOrgId);
    await _store.delete(key: _keyCachedPassport);
  }

  Future<void> clearAll() => _store.deleteAll();
}
