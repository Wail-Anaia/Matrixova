import 'package:flutter_test/flutter_test.dart';
import 'package:matrixova_mobile/core/errors/api_exception.dart';
import 'package:matrixova_mobile/core/network/api_client.dart';
import 'package:matrixova_mobile/core/storage/secure_storage_service.dart';
import 'package:matrixova_mobile/features/attendance/data/attendance_repository.dart';
import 'package:matrixova_mobile/features/attendance/data/offline_attendance_queue.dart';
import 'package:matrixova_mobile/features/attendance/domain/attendance_models.dart';

import 'api_client_test.dart';

class StubAttendanceRepository extends AttendanceRepository {
  bool failWithNetwork = false;
  bool failWithClientError = false;
  final List<String> dispatchedQrTokens = [];

  StubAttendanceRepository(SecureStorageService storage)
      : super(
          apiClient: ApiClient(
            baseUrl: 'http://localhost:8080/api/v1',
            storage: storage,
          ),
        );

  @override
  Future<AttendanceRecord> checkInWithQr({
    required String qrToken,
    required String branchId,
    String? notes,
  }) async {
    if (failWithNetwork) {
      throw const ApiException(
        code: 'NETWORK_UNREACHABLE',
        message: 'Offline',
        isNetworkError: true,
      );
    }
    if (failWithClientError) {
      throw const ApiException(
        statusCode: 400,
        code: 'INVALID_REQUEST',
        message: 'Bad payload',
      );
    }
    dispatchedQrTokens.add(qrToken);
    return AttendanceRecord(
      id: 'att-1',
      organizationId: 'org-1',
      branchId: branchId,
      customerId: 'cust-1',
      customerName: 'Alex Member',
      checkInTime: DateTime.now(),
      method: 'QR_CODE',
      status: 'APPROVED',
      isOpen: true,
    );
  }
}

void main() {
  test('OfflineAttendanceQueue deduplicates rapid identical QR scans and syncs cleanly', () async {
    final storage = SecureStorageService(store: InMemorySecureStore());
    final repo = StubAttendanceRepository(storage);
    final queue = OfflineAttendanceQueue(
      storage: storage,
      attendanceRepository: repo,
    );

    final first = await queue.enqueueQrCheckIn(
      qrToken: 'QR_ABC_123',
      branchId: 'branch-1',
    );
    final duplicate = await queue.enqueueQrCheckIn(
      qrToken: 'QR_ABC_123',
      branchId: 'branch-1',
    );

    expect(duplicate.clientEventId, first.clientEventId);
    expect(queue.pendingEvents.length, 1);

    // Network outage preserves pending status without consuming retries
    repo.failWithNetwork = true;
    final offlineSync = await queue.syncPending();
    expect(offlineSync.syncedCount, 0);
    expect(queue.pendingEvents.length, 1);
    expect(queue.pendingEvents.first.retryCount, 0);

    // Restoring connectivity flushes the queued event
    repo.failWithNetwork = false;
    final onlineSync = await queue.syncPending();
    expect(onlineSync.syncedCount, 1);
    expect(onlineSync.remainingPendingCount, 0);
    expect(repo.dispatchedQrTokens, ['QR_ABC_123']);
    expect(queue.events.first.status, QueuedEventStatus.synced);
  });

  test('OfflineAttendanceQueue marks terminal 4xx failures as failed', () async {
    final storage = SecureStorageService(store: InMemorySecureStore());
    final repo = StubAttendanceRepository(storage);
    final queue = OfflineAttendanceQueue(
      storage: storage,
      attendanceRepository: repo,
    );

    await queue.enqueueQrCheckIn(qrToken: 'QR_BAD', branchId: 'branch-1');
    repo.failWithClientError = true;

    final result = await queue.syncPending();
    expect(result.syncedCount, 0);
    expect(result.failedCount, 1);
    expect(queue.failedEvents.length, 1);
  });
}
