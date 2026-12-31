import 'package:flutter/foundation.dart';
import '../../../core/errors/api_exception.dart';
import '../../attendance/data/attendance_repository.dart';
import '../../attendance/domain/attendance_models.dart';
import '../../subscriptions/data/subscription_repository.dart';
import '../../subscriptions/domain/subscription_models.dart';
import '../data/customer_repository.dart';
import '../domain/customer_models.dart';

class PassportController extends ChangeNotifier {
  final CustomerRepository _customerRepo;
  final SubscriptionRepository _subscriptionRepo;
  final AttendanceRepository _attendanceRepo;

  List<CustomerSummary> _customers = const [];
  Customer360? _selectedPassport;
  List<SubscriptionSummary> _memberSubscriptions = const [];
  List<AttendanceRecord> _memberAttendances = const [];
  bool _isLoadingList = false;
  bool _isLoadingDetail = false;
  bool _isMutating = false;
  bool _showingCachedOffline = false;
  String? _errorMessage;
  String _searchQuery = '';

  PassportController({
    required CustomerRepository customerRepository,
    required SubscriptionRepository subscriptionRepository,
    required AttendanceRepository attendanceRepository,
  })  : _customerRepo = customerRepository,
        _subscriptionRepo = subscriptionRepository,
        _attendanceRepo = attendanceRepository;

  List<CustomerSummary> get customers => _customers;
  Customer360? get selectedPassport => _selectedPassport;
  List<SubscriptionSummary> get memberSubscriptions => _memberSubscriptions;
  List<AttendanceRecord> get memberAttendances => _memberAttendances;
  bool get isLoadingList => _isLoadingList;
  bool get isLoadingDetail => _isLoadingDetail;
  bool get isMutating => _isMutating;
  bool get showingCachedOffline => _showingCachedOffline;
  String? get errorMessage => _errorMessage;
  String get searchQuery => _searchQuery;

  Future<void> loadCustomers({String? query}) async {
    _searchQuery = query ?? _searchQuery;
    _isLoadingList = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final result = await _customerRepo.searchCustomers(
        query: _searchQuery,
        page: 0,
        size: 30,
      );
      _customers = result.items;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      if (e.isNetworkError && _selectedPassport == null) {
        final cached = await _customerRepo.getCachedPassport();
        if (cached != null) {
          _selectedPassport = cached;
          _showingCachedOffline = true;
        }
      }
    } finally {
      _isLoadingList = false;
      notifyListeners();
    }
  }

  Future<void> selectCustomer(String customerId) async {
    _isLoadingDetail = true;
    _showingCachedOffline = false;
    _errorMessage = null;
    notifyListeners();

    try {
      final passport = await _customerRepo.getCustomer360(customerId);
      _selectedPassport = passport;

      final subsFuture = _subscriptionRepo.searchSubscriptions(
        customerId: customerId,
        page: 0,
        size: 20,
      );
      final attFuture = _attendanceRepo.searchAttendance(
        customerId: customerId,
        page: 0,
        size: 15,
      );
      final results = await Future.wait([subsFuture, attFuture]);
      _memberSubscriptions =
          (results[0] as dynamic).items as List<SubscriptionSummary>;
      _memberAttendances =
          (results[1] as dynamic).items as List<AttendanceRecord>;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      if (e.isNetworkError) {
        final cached = await _customerRepo.getCachedPassport();
        if (cached != null && cached.profile.id == customerId) {
          _selectedPassport = cached;
          _showingCachedOffline = true;
        }
      }
    } finally {
      _isLoadingDetail = false;
      notifyListeners();
    }
  }

  Future<bool> rotateQrToken() async {
    final current = _selectedPassport;
    if (current == null) return false;

    _isMutating = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final freshQr = await _customerRepo.rotateQrToken(current.profile.id);
      _selectedPassport = Customer360(
        profile: current.profile,
        qrCredential: freshQr,
        timeline: current.timeline,
      );
      return true;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      return false;
    } finally {
      _isMutating = false;
      notifyListeners();
    }
  }

  Future<bool> pauseSubscription({
    required String subscriptionId,
    required String startDate,
    required String endDate,
    required String reason,
  }) async {
    _isMutating = true;
    _errorMessage = null;
    notifyListeners();
    try {
      await _subscriptionRepo.pauseSubscription(
        id: subscriptionId,
        freezeStartDate: startDate,
        freezeEndDate: endDate,
        reason: reason,
      );
      final custId = _selectedPassport?.profile.id;
      if (custId != null) {
        await selectCustomer(custId);
      }
      return true;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      return false;
    } finally {
      _isMutating = false;
      notifyListeners();
    }
  }

  Future<bool> resumeSubscription(String subscriptionId) async {
    _isMutating = true;
    _errorMessage = null;
    notifyListeners();
    try {
      await _subscriptionRepo.resumeSubscription(subscriptionId);
      final custId = _selectedPassport?.profile.id;
      if (custId != null) {
        await selectCustomer(custId);
      }
      return true;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      return false;
    } finally {
      _isMutating = false;
      notifyListeners();
    }
  }

  void reset() {
    _customers = const [];
    _selectedPassport = null;
    _memberSubscriptions = const [];
    _memberAttendances = const [];
    _showingCachedOffline = false;
    _errorMessage = null;
    _searchQuery = '';
    notifyListeners();
  }
}
