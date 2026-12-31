import 'dart:async';
import 'package:dio/dio.dart';
import 'package:flutter/foundation.dart';
import '../config/app_config.dart';
import '../errors/api_exception.dart';
import '../storage/secure_storage_service.dart';

typedef SessionExpiredCallback = void Function();

/// Centralized HTTP client configured with JWT Bearer authentication,
/// server-verified tenant selection header, and single-flight refresh-token rotation.
class ApiClient {
  final Dio _dio;
  final Dio _refreshDio;
  final SecureStorageService _storage;
  SessionExpiredCallback? onSessionExpired;

  Completer<bool>? _refreshCompleter;

  ApiClient({
    required String baseUrl,
    required SecureStorageService storage,
    Dio? dioOverride,
    Dio? refreshDioOverride,
    this.onSessionExpired,
  })  : _storage = storage,
        _dio = dioOverride ??
            Dio(
              BaseOptions(
                baseUrl: baseUrl,
                connectTimeout: AppConfig.connectTimeout,
                receiveTimeout: AppConfig.receiveTimeout,
                headers: const {
                  'Content-Type': 'application/json',
                  'Accept': 'application/json',
                },
              ),
            ),
        _refreshDio = refreshDioOverride ??
            Dio(
              BaseOptions(
                baseUrl: baseUrl,
                connectTimeout: AppConfig.connectTimeout,
                receiveTimeout: AppConfig.receiveTimeout,
                headers: const {
                  'Content-Type': 'application/json',
                  'Accept': 'application/json',
                },
              ),
            ) {
    _dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) async {
          final isAuthEndpoint = _isPublicAuthPath(options.path);
          if (!isAuthEndpoint) {
            final token = await _storage.getAccessToken();
            final orgId = await _storage.getActiveOrganizationId();

            if (token != null && token.isNotEmpty) {
              options.headers['Authorization'] = 'Bearer $token';
            }
            if (orgId != null && orgId.isNotEmpty) {
              // Tenant isolation is strictly verified server-side against DB memberships.
              options.headers['X-Organization-Id'] = orgId;
            }
          }
          return handler.next(options);
        },
        onError: (DioException error, handler) async {
          final status = error.response?.statusCode;
          final alreadyRetried = error.requestOptions.extra['_retried'] == true;
          final isAuthPath = _isAuthPath(error.requestOptions.path);

          if (status == 401 && !alreadyRetried && !isAuthPath) {
            final refreshed = await _refreshAccessTokenSingleFlight();
            if (refreshed) {
              final newAccessToken = await _storage.getAccessToken();
              final retryOptions = error.requestOptions;
              retryOptions.extra['_retried'] = true;
              if (newAccessToken != null && newAccessToken.isNotEmpty) {
                retryOptions.headers['Authorization'] = 'Bearer $newAccessToken';
              }
              try {
                final response = await _dio.fetch<dynamic>(retryOptions);
                return handler.resolve(response);
              } on DioException catch (retryError) {
                return handler.next(retryError);
              }
            }
          }

          return handler.next(error);
        },
      ),
    );
  }

  Dio get client => _dio;

  String get baseUrl => _dio.options.baseUrl;

  void updateBaseUrl(String newBaseUrl) {
    final trimmed = newBaseUrl.trim();
    _dio.options.baseUrl = trimmed;
    _refreshDio.options.baseUrl = trimmed;
  }

  bool _isPublicAuthPath(String path) {
    return path.contains('/auth/login') ||
        path.contains('/auth/register') ||
        path.contains('/auth/refresh-token');
  }

  bool _isAuthPath(String path) {
    return _isPublicAuthPath(path) || path.contains('/auth/logout');
  }

  /// Ensures concurrent 401 requests coalesce onto a single `/auth/refresh-token`
  /// call so backend breach-detection does not flag parallel token rotation.
  Future<bool> _refreshAccessTokenSingleFlight() async {
    if (_refreshCompleter != null) {
      return _refreshCompleter!.future;
    }

    final completer = Completer<bool>();
    _refreshCompleter = completer;

    try {
      final refreshToken = await _storage.getRefreshToken();
      if (refreshToken == null || refreshToken.isEmpty) {
        await _handleUnrecoverableSession();
        completer.complete(false);
        return false;
      }

      final response = await _refreshDio.post<Map<String, dynamic>>(
        '/auth/refresh-token',
        data: {'refreshToken': refreshToken},
      );

      final envelope = response.data;
      final data = envelope?['data'] as Map<String, dynamic>?;
      final newAccess = data?['accessToken']?.toString();
      final newRefresh = data?['refreshToken']?.toString();

      if (newAccess == null ||
          newAccess.isEmpty ||
          newRefresh == null ||
          newRefresh.isEmpty) {
        await _handleUnrecoverableSession();
        completer.complete(false);
        return false;
      }

      await _storage.saveTokens(
        accessToken: newAccess,
        refreshToken: newRefresh,
      );
      completer.complete(true);
      return true;
    } catch (e) {
      debugPrint('Refresh token rotation failed: $e');
      await _handleUnrecoverableSession();
      completer.complete(false);
      return false;
    } finally {
      _refreshCompleter = null;
    }
  }

  Future<void> _handleUnrecoverableSession() async {
    await _storage.clearSessionTokens();
    onSessionExpired?.call();
  }

  Future<T> getData<T>(
    String path, {
    Map<String, dynamic>? queryParameters,
    required T Function(dynamic data) parser,
  }) async {
    try {
      final response = await _dio.get<Map<String, dynamic>>(
        path,
        queryParameters: queryParameters,
      );
      return parser(response.data?['data']);
    } on DioException catch (e) {
      throw ApiException.fromDioException(e);
    }
  }

  Future<T> postData<T>(
    String path, {
    dynamic data,
    Map<String, dynamic>? queryParameters,
    Map<String, String>? headers,
    required T Function(dynamic data) parser,
  }) async {
    try {
      final response = await _dio.post<Map<String, dynamic>>(
        path,
        data: data,
        queryParameters: queryParameters,
        options: headers != null ? Options(headers: headers) : null,
      );
      return parser(response.data?['data']);
    } on DioException catch (e) {
      throw ApiException.fromDioException(e);
    }
  }
}
