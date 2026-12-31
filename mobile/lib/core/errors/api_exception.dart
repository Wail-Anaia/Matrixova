import 'package:dio/dio.dart';

class FieldValidationError {
  final String field;
  final String message;

  const FieldValidationError({required this.field, required this.message});

  factory FieldValidationError.fromJson(Map<String, dynamic> json) {
    return FieldValidationError(
      field: json['field']?.toString() ?? '',
      message: json['message']?.toString() ?? '',
    );
  }
}

class ApiException implements Exception {
  final int? statusCode;
  final String code;
  final String message;
  final List<FieldValidationError> validationErrors;
  final bool isNetworkError;
  final bool isUnauthorized;

  const ApiException({
    this.statusCode,
    required this.code,
    required this.message,
    this.validationErrors = const [],
    this.isNetworkError = false,
    this.isUnauthorized = false,
  });

  factory ApiException.fromDioException(DioException error) {
    if (error.type == DioExceptionType.connectionTimeout ||
        error.type == DioExceptionType.sendTimeout ||
        error.type == DioExceptionType.receiveTimeout ||
        error.type == DioExceptionType.connectionError) {
      return const ApiException(
        code: 'NETWORK_UNREACHABLE',
        message: 'Unable to reach the server. Check your connection.',
        isNetworkError: true,
      );
    }

    final response = error.response;
    final status = response?.statusCode;
    final data = response?.data;

    if (data is Map<String, dynamic>) {
      final rawErrors = data['errors'];
      final fieldErrors = rawErrors is List
          ? rawErrors
              .whereType<Map<String, dynamic>>()
              .map(FieldValidationError.fromJson)
              .toList()
          : const <FieldValidationError>[];

      return ApiException(
        statusCode: status,
        code: data['code']?.toString() ?? 'HTTP_${status ?? 500}',
        message: data['message']?.toString() ??
            error.message ??
            'Request failed with status $status',
        validationErrors: fieldErrors,
        isUnauthorized: status == 401,
      );
    }

    return ApiException(
      statusCode: status,
      code: status != null ? 'HTTP_$status' : 'UNKNOWN_ERROR',
      message: error.message ?? 'Unexpected communication error',
      isUnauthorized: status == 401,
      isNetworkError: response == null,
    );
  }

  @override
  String toString() => 'ApiException($code, status=$statusCode): $message';
}
