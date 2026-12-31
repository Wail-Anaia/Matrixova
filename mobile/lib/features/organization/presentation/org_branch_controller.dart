import 'package:flutter/foundation.dart';
import '../../../core/errors/api_exception.dart';
import '../../../core/storage/preferences_service.dart';
import '../data/organization_repository.dart';
import '../domain/branch_model.dart';

class OrgBranchController extends ChangeNotifier {
  final OrganizationRepository _repository;
  final PreferencesService _preferences;

  List<BranchModel> _branches = const [];
  String? _activeBranchId;
  bool _isLoading = false;
  String? _errorMessage;

  OrgBranchController({
    required OrganizationRepository repository,
    required PreferencesService preferences,
  })  : _repository = repository,
        _preferences = preferences;

  List<BranchModel> get branches => _branches;
  String? get activeBranchId => _activeBranchId;
  bool get isLoading => _isLoading;
  String? get errorMessage => _errorMessage;

  BranchModel? get activeBranch {
    if (_activeBranchId == null) return _branches.isNotEmpty ? _branches.first : null;
    for (final b in _branches) {
      if (b.id == _activeBranchId) return b;
    }
    return _branches.isNotEmpty ? _branches.first : null;
  }

  Future<void> loadBranches() async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final fetched = await _repository.fetchBranches();
      _branches = fetched;

      final savedId = await _preferences.getActiveBranchId();
      final matchesSaved = savedId != null && fetched.any((b) => b.id == savedId);
      if (matchesSaved) {
        _activeBranchId = savedId;
      } else if (fetched.isNotEmpty) {
        final preferred = fetched.firstWhere(
          (b) => b.isActive,
          orElse: () => fetched.first,
        );
        _activeBranchId = preferred.id;
        await _preferences.setActiveBranchId(preferred.id);
      } else {
        _activeBranchId = null;
      }
    } on ApiException catch (e) {
      _errorMessage = e.message;
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> selectBranch(String branchId) async {
    _activeBranchId = branchId;
    await _preferences.setActiveBranchId(branchId);
    notifyListeners();
  }

  void reset() {
    _branches = const [];
    _activeBranchId = null;
    _errorMessage = null;
    notifyListeners();
  }
}
