import 'dart:convert';
import '../../../core/network/api_client.dart';
import '../../../core/network/paged_result.dart';
import '../../../core/storage/secure_storage_service.dart';
import '../domain/customer_models.dart';

class CustomerRepository {
  final ApiClient _apiClient;
  final SecureStorageService _storage;

  CustomerRepository({
    required ApiClient apiClient,
    required SecureStorageService storage,
  })  : _apiClient = apiClient,
        _storage = storage;

  Future<PagedResult<CustomerSummary>> searchCustomers({
    String? query,
    String? status,
    String? branchId,
    int page = 0,
    int size = 25,
  }) {
    final params = <String, dynamic>{
      'page': page,
      'size': size,
      if (query != null && query.trim().isNotEmpty) 'query': query.trim(),
      if (status != null && status.isNotEmpty) 'status': status,
      if (branchId != null && branchId.isNotEmpty) 'branchId': branchId,
    };

    return _apiClient.getData<PagedResult<CustomerSummary>>(
      '/customers',
      queryParameters: params,
      parser: (data) => PagedResult.fromJson(
        Map<String, dynamic>.from(data as Map),
        CustomerSummary.fromJson,
      ),
    );
  }

  Future<Customer360> getCustomer360(String customerId) async {
    final result = await _apiClient.getData<Customer360>(
      '/customers/$customerId/360',
      parser: (data) =>
          Customer360.fromJson(Map<String, dynamic>.from(data as Map)),
    );
    // Persist encrypted offline digital passport snapshot for resilience.
    await _storage.saveCachedPassportJson(jsonEncode(result.toJson()));
    return result;
  }

  Future<CustomerQrCredential> getQrStatus(String customerId) {
    return _apiClient.getData<CustomerQrCredential>(
      '/customers/$customerId/qr/status',
      parser: (data) =>
          CustomerQrCredential.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<CustomerQrCredential> rotateQrToken(String customerId) {
    return _apiClient.postData<CustomerQrCredential>(
      '/customers/$customerId/qr/rotate',
      parser: (data) =>
          CustomerQrCredential.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<Customer360?> getCachedPassport() async {
    final raw = await _storage.getCachedPassportJson();
    if (raw == null || raw.isEmpty) return null;
    try {
      final map = jsonDecode(raw) as Map<String, dynamic>;
      return Customer360.fromJson(map);
    } catch (_) {
      return null;
    }
  }
}
