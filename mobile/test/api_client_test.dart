import 'dart:async';
import 'dart:convert';
import 'dart:typed_data';
import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:matrixova_mobile/core/network/api_client.dart';
import 'package:matrixova_mobile/core/storage/secure_storage_service.dart';

class InMemorySecureStore implements SecureKeyValueStore {
  final Map<String, String> _data = {};

  @override
  Future<void> delete({required String key}) async => _data.remove(key);

  @override
  Future<void> deleteAll() async => _data.clear();

  @override
  Future<String?> read({required String key}) async => _data[key];

  @override
  Future<void> write({required String key, required String? value}) async {
    if (value == null) {
      _data.remove(key);
    } else {
      _data[key] = value;
    }
  }
}

class FakeHttpAdapter implements HttpClientAdapter {
  final Future<ResponseBody> Function(RequestOptions options) handler;

  FakeHttpAdapter(this.handler);

  @override
  void close({bool force = false}) {}

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<Uint8List>? requestStream,
    Future<void>? cancelFuture,
  ) =>
      handler(options);
}

ResponseBody jsonResponse(int statusCode, Map<String, dynamic> body) {
  return ResponseBody.fromString(
    jsonEncode(body),
    statusCode,
    headers: {
      Headers.contentTypeHeader: [Headers.jsonContentType],
    },
  );
}

void main() {
  test('ApiClient coalesces concurrent 401s into a single refresh-token rotation', () async {
    final store = InMemorySecureStore();
    final secureStorage = SecureStorageService(store: store);
    await secureStorage.saveTokens(
      accessToken: 'expired-access',
      refreshToken: 'valid-refresh-1',
    );
    await secureStorage.saveActiveOrganizationId('org-111');

    int refreshCalls = 0;
    final refreshDio = Dio(BaseOptions(baseUrl: 'http://localhost:8080/api/v1'));
    refreshDio.httpClientAdapter = FakeHttpAdapter((options) async {
      refreshCalls++;
      expect(options.path, '/auth/refresh-token');
      await Future<void>.delayed(const Duration(milliseconds: 25));
      return jsonResponse(200, {
        'success': true,
        'data': {
          'accessToken': 'fresh-access-2',
          'refreshToken': 'fresh-refresh-2',
        },
      });
    });

    final mainDio = Dio(BaseOptions(baseUrl: 'http://localhost:8080/api/v1'));
    mainDio.httpClientAdapter = FakeHttpAdapter((options) async {
      expect(options.headers['X-Organization-Id'], 'org-111');
      if (options.headers['Authorization'] == 'Bearer expired-access') {
        return jsonResponse(401, {
          'code': 'TOKEN_EXPIRED',
          'message': 'Access token expired',
        });
      }
      return jsonResponse(200, {
        'success': true,
        'data': {'ok': true},
      });
    });

    final client = ApiClient(
      baseUrl: 'http://localhost:8080/api/v1',
      storage: secureStorage,
      dioOverride: mainDio,
      refreshDioOverride: refreshDio,
    );

    final results = await Future.wait([
      client.getData<Map<String, dynamic>>(
        '/organizations/current',
        parser: (d) => Map<String, dynamic>.from(d as Map),
      ),
      client.getData<Map<String, dynamic>>(
        '/organizations/current/branches',
        parser: (d) => Map<String, dynamic>.from(d as Map),
      ),
    ]);

    expect(refreshCalls, 1);
    expect(results[0]['ok'], true);
    expect(results[1]['ok'], true);
    expect(await secureStorage.getAccessToken(), 'fresh-access-2');
    expect(await secureStorage.getRefreshToken(), 'fresh-refresh-2');
  });

  test('ApiClient clears tokens and notifies when refresh rotation fails', () async {
    final store = InMemorySecureStore();
    final secureStorage = SecureStorageService(store: store);
    await secureStorage.saveTokens(
      accessToken: 'expired-access',
      refreshToken: 'revoked-refresh',
    );

    bool sessionExpiredCalled = false;
    final refreshDio = Dio(BaseOptions(baseUrl: 'http://localhost:8080/api/v1'));
    refreshDio.httpClientAdapter = FakeHttpAdapter((_) async {
      return jsonResponse(401, {
        'code': 'TOKEN_COMPROMISED',
        'message': 'Session invalidated',
      });
    });

    final mainDio = Dio(BaseOptions(baseUrl: 'http://localhost:8080/api/v1'));
    mainDio.httpClientAdapter = FakeHttpAdapter((_) async {
      return jsonResponse(401, {
        'code': 'UNAUTHORIZED',
        'message': 'Unauthorized',
      });
    });

    final client = ApiClient(
      baseUrl: 'http://localhost:8080/api/v1',
      storage: secureStorage,
      dioOverride: mainDio,
      refreshDioOverride: refreshDio,
      onSessionExpired: () => sessionExpiredCalled = true,
    );

    await expectLater(
      () => client.getData<dynamic>('/auth/me', parser: (d) => d),
      throwsException,
    );

    expect(sessionExpiredCalled, true);
    expect(await secureStorage.getAccessToken(), isNull);
    expect(await secureStorage.getRefreshToken(), isNull);
  });
}
