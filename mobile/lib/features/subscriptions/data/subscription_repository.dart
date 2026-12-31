import '../../../core/network/api_client.dart';
import '../../../core/network/paged_result.dart';
import '../domain/subscription_models.dart';

class SubscriptionRepository {
  final ApiClient _apiClient;

  SubscriptionRepository({required ApiClient apiClient}) : _apiClient = apiClient;

  Future<PagedResult<SubscriptionSummary>> searchSubscriptions({
    String? customerId,
    String? status,
    int page = 0,
    int size = 20,
  }) {
    final params = <String, dynamic>{
      'page': page,
      'size': size,
      if (customerId != null && customerId.isNotEmpty) 'customerId': customerId,
      if (status != null && status.isNotEmpty) 'status': status,
    };

    return _apiClient.getData<PagedResult<SubscriptionSummary>>(
      '/subscriptions',
      queryParameters: params,
      parser: (data) => PagedResult.fromJson(
        Map<String, dynamic>.from(data as Map),
        SubscriptionSummary.fromJson,
      ),
    );
  }

  Future<SubscriptionDetail> getSubscriptionById(String id) {
    return _apiClient.getData<SubscriptionDetail>(
      '/subscriptions/$id',
      parser: (data) =>
          SubscriptionDetail.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<SubscriptionDetail> pauseSubscription({
    required String id,
    required String freezeStartDate,
    required String freezeEndDate,
    required String reason,
  }) {
    return _apiClient.postData<SubscriptionDetail>(
      '/subscriptions/$id/pause',
      data: {
        'freezeStartDate': freezeStartDate,
        'freezeEndDate': freezeEndDate,
        'reason': reason,
      },
      parser: (data) =>
          SubscriptionDetail.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<SubscriptionDetail> resumeSubscription(String id, {String? reason}) {
    return _apiClient.postData<SubscriptionDetail>(
      '/subscriptions/$id/resume',
      data: reason != null ? {'reason': reason} : null,
      parser: (data) =>
          SubscriptionDetail.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<SubscriptionDetail> cancelSubscription(String id, {String? reason}) {
    return _apiClient.postData<SubscriptionDetail>(
      '/subscriptions/$id/cancel',
      data: {
        'immediate': true,
        if (reason != null && reason.isNotEmpty) 'reason': reason,
      },
      parser: (data) =>
          SubscriptionDetail.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }
}
