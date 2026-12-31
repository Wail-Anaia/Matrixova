import 'package:flutter/foundation.dart';
import '../../../core/errors/api_exception.dart';
import '../data/attendance_repository.dart';
import '../data/offline_attendance_queue.dart';
import '../domain/attendance_models.dart';

class ScanOutcome {
  final AttendanceRecord? record;
  final QueuedAttendanceEvent? queuedEvent;

  const ScanOutcome({this.record, this.queuedEvent});

  bool get isQueuedOffline => queuedEvent != null;
}

class AttendanceController extends ChangeNotifier {
  final AttendanceRepository _repository;
  final OfflineAttendanceQueue _offlineQueue;

  BranchOccupancy? _occupancy;
  List<AttendanceRecord> _liveAttendees = const [];
  List<AttendanceRecord> _history = const [];
  ScanOutcome? _lastScanOutcome;
  String _statusFilter = '';
  bool _isLoading = false;
  bool _isSubmittingScan = false;
  bool _isSyncing = false;
  bool _isOfflineMode = false;
  String? _errorMessage;

  AttendanceController({
    required AttendanceRepository repository,
    required OfflineAttendanceQueue offlineQueue,
  })  : _repository = repository,
        _offlineQueue = offlineQueue;

  BranchOccupancy? get occupancy => _occupancy;
  List<AttendanceRecord> get liveAttendees => _liveAttendees;
  List<AttendanceRecord> get history => _history;
  ScanOutcome? get lastScanOutcome => _lastScanOutcome;
  String get statusFilter => _statusFilter;
  bool get isLoading => _isLoading;
  bool get isSubmittingScan => _isSubmittingScan;
  bool get isSyncing => _isSyncing;
  bool get isOfflineMode => _isOfflineMode;
  String? get errorMessage => _errorMessage;
  List<QueuedAttendanceEvent> get queuedEvents => _offlineQueue.events;
  int get pendingQueueCount => _offlineQueue.pendingEvents.length;
  int get failedQueueCount => _offlineQueue.failedEvents.length;

  Future<void> initialize() async {
    await _offlineQueue.ensureLoaded();
    notifyListeners();
  }

  Future<void> refreshBranchDashboard(String? branchId) async {
    await _offlineQueue.ensureLoaded();
    if (branchId == null || branchId.isEmpty) {
      notifyListeners();
      return;
    }

    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final occFuture = _repository.getBranchOccupancy(branchId);
      final liveFuture = _repository.getLiveAttendees(branchId: branchId);
      final histFuture = _repository.searchAttendance(
        branchId: branchId,
        status: _statusFilter.isNotEmpty ? _statusFilter : null,
      );

      final results = await Future.wait([occFuture, liveFuture, histFuture]);
      _occupancy = results[0] as BranchOccupancy;
      _liveAttendees = results[1] as List<AttendanceRecord>;
      _history = (results[2] as dynamic).items as List<AttendanceRecord>;
      _isOfflineMode = false;

      // Connectivity succeeded — opportunistically flush pending offline queue.
      if (pendingQueueCount > 0 && !_isSyncing) {
        await syncOfflineQueue(branchId: branchId);
      }
    } on ApiException catch (e) {
      _errorMessage = e.message;
      if (e.isNetworkError) {
        _isOfflineMode = true;
      }
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> loadHistory(String? branchId, {String? statusFilter}) async {
    if (statusFilter != null) {
      _statusFilter = statusFilter;
    }
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final res = await _repository.searchAttendance(
        branchId: branchId,
        status: _statusFilter.isNotEmpty ? _statusFilter : null,
      );
      _history = res.items;
      _isOfflineMode = false;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      if (e.isNetworkError) _isOfflineMode = true;
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<ScanOutcome?> submitQrCheckIn({
    required String qrToken,
    required String branchId,
  }) async {
    if (qrToken.trim().isEmpty) return null;
    _isSubmittingScan = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final record = await _repository.checkInWithQr(
        qrToken: qrToken,
        branchId: branchId,
      );
      _isOfflineMode = false;
      _lastScanOutcome = ScanOutcome(record: record);
      await refreshBranchDashboard(branchId);
      return _lastScanOutcome;
    } on ApiException catch (e) {
      if (e.isNetworkError) {
        _isOfflineMode = true;
        final queued = await _offlineQueue.enqueueQrCheckIn(
          qrToken: qrToken,
          branchId: branchId,
        );
        _lastScanOutcome = ScanOutcome(queuedEvent: queued);
        return _lastScanOutcome;
      }
      _errorMessage = e.message;
      return null;
    } finally {
      _isSubmittingScan = false;
      notifyListeners();
    }
  }

  Future<ScanOutcome?> submitManualCheckIn({
    required String customerId,
    required String branchId,
  }) async {
    _isSubmittingScan = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final record = await _repository.checkInManual(
        customerId: customerId,
        branchId: branchId,
      );
      _isOfflineMode = false;
      _lastScanOutcome = ScanOutcome(record: record);
      await refreshBranchDashboard(branchId);
      return _lastScanOutcome;
    } on ApiException catch (e) {
      if (e.isNetworkError) {
        _isOfflineMode = true;
        final queued = await _offlineQueue.enqueueManualCheckIn(
          customerId: customerId,
          branchId: branchId,
        );
        _lastScanOutcome = ScanOutcome(queuedEvent: queued);
        return _lastScanOutcome;
      }
      _errorMessage = e.message;
      return null;
    } finally {
      _isSubmittingScan = false;
      notifyListeners();
    }
  }

  Future<void> submitCheckOut({
    required String attendanceId,
    required String branchId,
  }) async {
    _errorMessage = null;
    notifyListeners();
    try {
      await _repository.checkOut(attendanceId);
      _isOfflineMode = false;
      await refreshBranchDashboard(branchId);
    } on ApiException catch (e) {
      if (e.isNetworkError) {
        _isOfflineMode = true;
        final queued = await _offlineQueue.enqueueCheckOutById(
          attendanceId: attendanceId,
          branchId: branchId,
        );
        _lastScanOutcome = ScanOutcome(queuedEvent: queued);
        notifyListeners();
        return;
      }
      _errorMessage = e.message;
      notifyListeners();
    }
  }

  Future<ScanOutcome?> submitCheckOutByQr({
    required String qrToken,
    required String branchId,
  }) async {
    if (qrToken.trim().isEmpty) return null;
    _isSubmittingScan = true;
    _errorMessage = null;
    notifyListeners();
    try {
      final record = await _repository.checkOutByQr(qrToken);
      _isOfflineMode = false;
      _lastScanOutcome = ScanOutcome(record: record);
      await refreshBranchDashboard(branchId);
      return _lastScanOutcome;
    } on ApiException catch (e) {
      if (e.isNetworkError) {
        _isOfflineMode = true;
        final queued = await _offlineQueue.enqueueCheckOutByQr(
          qrToken: qrToken,
          branchId: branchId,
        );
        _lastScanOutcome = ScanOutcome(queuedEvent: queued);
        return _lastScanOutcome;
      }
      _errorMessage = e.message;
      return null;
    } finally {
      _isSubmittingScan = false;
      notifyListeners();
    }
  }

  Future<SyncSummary> syncOfflineQueue({
    String? branchId,
    bool includeFailed = false,
  }) async {
    _isSyncing = true;
    notifyListeners();
    try {
      final summary = await _offlineQueue.syncPending(
        includeFailed: includeFailed,
      );
      if (summary.syncedCount > 0) {
        _isOfflineMode = false;
        if (branchId != null && branchId.isNotEmpty) {
          await refreshBranchDashboard(branchId);
        }
      }
      return summary;
    } finally {
      _isSyncing = false;
      notifyListeners();
    }
  }

  Future<void> clearSyncedQueue() async {
    await _offlineQueue.clearSynced();
    notifyListeners();
  }

  void dismissLastScan() {
    _lastScanOutcome = null;
    notifyListeners();
  }

  void reset() {
    _occupancy = null;
    _liveAttendees = const [];
    _history = const [];
    _lastScanOutcome = null;
    _statusFilter = '';
    _isOfflineMode = false;
    _errorMessage = null;
    notifyListeners();
  }
}
