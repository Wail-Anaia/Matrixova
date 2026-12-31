import '../../../core/network/api_client.dart';
import '../../auth/domain/auth_models.dart';
import '../domain/branch_model.dart';

class OrganizationRepository {
  final ApiClient _apiClient;

  OrganizationRepository({required ApiClient apiClient}) : _apiClient = apiClient;

  Future<OrganizationModel> fetchCurrentOrganization() {
    return _apiClient.getData<OrganizationModel>(
      '/organizations/current',
      parser: (data) =>
          OrganizationModel.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<List<BranchModel>> fetchBranches() {
    return _apiClient.getData<List<BranchModel>>(
      '/organizations/current/branches',
      parser: (data) {
        final list = data as List<dynamic>? ?? const [];
        return list
            .whereType<Map<String, dynamic>>()
            .map(BranchModel.fromJson)
            .toList();
      },
    );
  }
}
