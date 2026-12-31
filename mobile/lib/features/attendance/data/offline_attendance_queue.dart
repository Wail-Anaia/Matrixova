import 'dart:convert';
import '../../../core/errors/api_exception.dart';
import '../../../core/storage/secure_storage_service.dart';
import '../../../core/utils/uuid_v4.dart';
import '../domain/attendance_models.dart';
import 'attendance_repository.dart';

class SyncSummary {
  final int syncedCount;
  final int failedCount;
  final int remainingPendingCount;
  final bool stoppedByUnauthorized;

  const SyncSummary({
    required this.syncedCount,
    required this.failedCount,
    required this.remainingPendingCount,
    this.stoppedByUnauthorized = false,
  });
}

/// Encrypted, single-flight offline queue for resilient front-desk check-ins
/// during connectivity dropouts. Prevents duplicate enqueues and safely
/// deduplicates against server-side cooldown & open-session guards on sync.
class OfflineAttendanceQueue {
  static const int maxRetries = 5;

  final SecureStorageService _storage;
  final AttendanceRepository _attendanceRepository;

  List<QueuedAttendanceEvent> _events = [];
  bool _loaded = false;
  bool _isSyncing = false;

  OfflineAttendanceQueue({
    required SecureStorageService storage,
    required AttendanceRepository attendanceRepository,
  })  : _storage = storage,
        _attendanceRepository = attendanceRepository;

  bool get isSyncing => _isSyncing;

  List<QueuedAttendanceEvent> get events => List.unmodifiable(_events);

  List<QueuedAttendanceEvent> get pendingEvents => _events
      .where((e) => e.status == QueuedEventStatus.pendingSync)
      .toList(growable: false);

  List<QueuedAttendanceEvent> get failedEvents => _events
      .where((e) => e.status == QueuedEventStatus.failed)
      .toList(growable: false);

  Future<void> ensureLoaded() async {
    if (_loaded) return;
    final raw = await _storage.getOfflineQueueJson();
    if (raw != null && raw.isNotEmpty) {
      try {
        final decoded = jsonDecode(raw) as List<dynamic>;
        _events = decoded
            .whereType<Map<String, dynamic>>()
            .map(QueuedAttendanceEvent.fromJson)
            // Recover any interrupted `syncing` items back to `pendingSync`.
            .map((e) => e.status == QueuedEventStatus.syncing
                ? e.copyWith(status: QueuedEventStatus.pendingSync)
                : e)
            .toList();
      } catch (_) {
        _events = [];
      }
    }
    _loaded = true;
  }

  Future<QueuedAttendanceEvent> enqueueQrCheckIn({
    required String qrToken,
    required String branchId,
  }) async {
    await ensureLoaded();
    final normalizedToken = qrToken.trim();

    // Prevent rapid double-queueing for the exact same QR within 15 seconds.
    final now = DateTime.now().toUtc();
    for (final existing in _events.reversed) {
      if (existing.action == QueuedAttendanceAction.qrCheckIn &&
          existing.branchId == branchId &&
          existing.qrToken == normalizedToken &&
          existing.status == QueuedEventStatus.pendingSync &&
          now.difference(existing.queuedAt.toUtc()).inSeconds.abs() < 15) {
        return existing;
      }
    }

    final event = QueuedAttendanceEvent(
      clientEventId: generateUuidV4(),
      action: QueuedAttendanceAction.qrCheckIn,
      branchId: branchId,
      qrToken: normalizedToken,
      queuedAt: now,
    );
    _events = [..._events, event];
    await _persist();
    return event;
  }

  Future<QueuedAttendanceEvent> enqueueManualCheckIn({
    required String customerId,
    required String branchId,
  }) async {
    await ensureLoaded();
    final now = DateTime.now().toUtc();
    final event = QueuedAttendanceEvent(
      clientEventId: generateUuidV4(),
      action: QueuedAttendanceAction.manualCheckIn,
      branchId: branchId,
      customerId: customerId,
      queuedAt: now,
    );
    _events = [..._events, event];
    await _persist();
    return event;
  }

  Future<QueuedAttendanceEvent> enqueueCheckOutByQr({
    required String qrToken,
    required String branchId,
  }) async {
    await ensureLoaded();
    final event = QueuedAttendanceEvent(
      clientEventId: generateUuidV4(),
      action: QueuedAttendanceAction.checkOutByQr,
      branchId: branchId,
      qrToken: qrToken.trim(),
      queuedAt: DateTime.now().toUtc(),
    );
    _events = [..._events, event];
    await _persist();
    return event;
  }

  Future<QueuedAttendanceEvent> enqueueCheckOutById({
    required String attendanceId,
    required String branchId,
  }) async {
    await ensureLoaded();
    final event = QueuedAttendanceEvent(
      clientEventId: generateUuidV4(),
      action: QueuedAttendanceAction.checkOutById,
      branchId: branchId,
      attendanceId: attendanceId,
      queuedAt: DateTime.now().toUtc(),
    );
    _events = [..._events, event];
    await _persist();
    return event;
  }

  Future<SyncSummary> syncPending({bool includeFailed = false}) async {
    await ensureLoaded();
    if (_isSyncing) {
      return SyncSummary(
        syncedCount: 0,
        failedCount: 0,
        remainingPendingCount: pendingEvents.length,
      );
    }

    _isSyncing = true;
    int syncedCount = 0;
    int failedCount = 0;
    bool stoppedUnauthorized = false;

    try {
      for (var i = 0; i < _events.length; i++) {
        final item = _events[i];
        final shouldProcess = item.status == QueuedEventStatus.pendingSync ||
            (includeFailed &&
                item.status == QueuedEventStatus.failed &&
                item.retryCount < maxRetries);

        if (!shouldProcess) continue;

        _events[i] = item.copyWith(
          status: QueuedEventStatus.syncing,
          clearError: true,
        );
        await _persist();

        try {
          final record = await _dispatchEvent(item);
          _events[i] = item.copyWith(
            status: QueuedEventStatus.synced,
            serverStatus: record.status,
            clearError: true,
          );
          syncedCount++;
          await _persist();
        } on ApiException catch (e) {
          if (e.isUnauthorized) {
            _events[i] = item.copyWith(
              status: QueuedEventStatus.pendingSync,
              lastError: e.message,
            );
            stoppedUnauthorized = true;
            await _persist();
            break;
          }

          if (e.isNetworkError) {
            // Still offline: keep pending without exhausting retry quota.
            _events[i] = item.copyWith(
              status: QueuedEventStatus.pendingSync,
              lastError: e.message,
            );
            await _persist();
            break;
          }

          // Server returned a deterministic client/server error (4xx/5xx)
          final nextRetries = item.retryCount + 1;
          final isTerminalClientError =
              e.statusCode != null && e.statusCode! >= 400 && e.statusCode! < 500;
          _events[i] = item.copyWith(
            status: (isTerminalClientError || nextRetries >= maxRetries)
                ? QueuedEventStatus.failed
                : QueuedEventStatus.pendingSync,
            retryCount: nextRetries,
            lastError: '${e.code}: ${e.message}',
          );
          failedCount++;
          await _persist();
        }
      }
    } finally {
      _isSyncing = false;
    }

    return SyncSummary(
      syncedCount: syncedCount,
      failedCount: failedCount,
      remainingPendingCount: pendingEvents.length,
      stoppedByUnauthorized: stoppedUnauthorized,
    );
  }

  Future<void> clearSynced() async {
    await ensureLoaded();
    _events = _events
        .where((e) => e.status != QueuedEventStatus.synced)
        .toList();
    await _persist();
  }

  Future<void> clearAll() async {
    _events = [];
    _loaded = true;
    await _storage.saveOfflineQueueJson('[]');
  }

  Future<AttendanceRecord> _dispatchEvent(QueuedAttendanceEvent item) {
    switch (item.action) {
      case QueuedAttendanceAction.qrCheckIn:
        return _attendanceRepository.checkInWithQr(
          qrToken: item.qrToken ?? '',
          branchId: item.branchId,
          notes: 'Offline sync ($item.clientEventId)',
        );
      case QueuedAttendanceAction.manualCheckIn:
        return _attendanceRepository.checkInManual(
          customerId: item.customerId ?? '',
          branchId: item.branchId,
          notes: 'Offline sync (${item.clientEventId})',
        );
      case QueuedAttendanceAction.checkOutById:
        return _attendanceRepository.checkOut(item.attendanceId ?? '');
      case QueuedAttendanceAction.checkOutByQr:
        return _attendanceRepository.checkOutByQr(item.qrToken ?? '');
    }
  }

  Future<void> _persist() async {
    final encoded = jsonEncode(_events.map((e) => e.toJson()).toList());
    await _storage.saveOfflineQueueJson(encoded);
  }
}
