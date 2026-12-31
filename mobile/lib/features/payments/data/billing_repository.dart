import '../../../core/network/api_client.dart';
import '../../../core/network/paged_result.dart';
import '../domain/billing_models.dart';

class BillingRepository {
  final ApiClient _apiClient;

  BillingRepository({required ApiClient apiClient}) : _apiClient = apiClient;

  Future<PagedResult<InvoiceModel>> searchInvoices({
    String? customerId,
    String? status,
    String? query,
    int page = 0,
    int size = 25,
  }) {
    final params = <String, dynamic>{
      'page': page,
      'size': size,
      if (customerId != null && customerId.isNotEmpty) 'customerId': customerId,
      if (status != null && status.isNotEmpty) 'status': status,
      if (query != null && query.trim().isNotEmpty) 'query': query.trim(),
    };

    return _apiClient.getData<PagedResult<InvoiceModel>>(
      '/invoices',
      queryParameters: params,
      parser: (data) => PagedResult.fromJson(
        Map<String, dynamic>.from(data as Map),
        InvoiceModel.fromJson,
      ),
    );
  }

  Future<InvoiceModel> getInvoiceById(String invoiceId) {
    return _apiClient.getData<InvoiceModel>(
      '/invoices/$invoiceId',
      parser: (data) =>
          InvoiceModel.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<PagedResult<PaymentModel>> searchPayments({
    String? customerId,
    String? invoiceId,
    String? status,
    int page = 0,
    int size = 25,
  }) {
    final params = <String, dynamic>{
      'page': page,
      'size': size,
      if (customerId != null && customerId.isNotEmpty) 'customerId': customerId,
      if (invoiceId != null && invoiceId.isNotEmpty) 'invoiceId': invoiceId,
      if (status != null && status.isNotEmpty) 'status': status,
    };

    return _apiClient.getData<PagedResult<PaymentModel>>(
      '/payments',
      queryParameters: params,
      parser: (data) => PagedResult.fromJson(
        Map<String, dynamic>.from(data as Map),
        PaymentModel.fromJson,
      ),
    );
  }

  Future<List<PaymentModel>> getPaymentsByInvoice(String invoiceId) {
    return _apiClient.getData<List<PaymentModel>>(
      '/payments/invoice/$invoiceId',
      parser: (data) {
        final list = data as List<dynamic>? ?? const [];
        return list
            .whereType<Map<String, dynamic>>()
            .map(PaymentModel.fromJson)
            .toList();
      },
    );
  }
}
