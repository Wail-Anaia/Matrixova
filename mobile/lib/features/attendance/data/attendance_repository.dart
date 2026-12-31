import '../../../core/network/api_client.dart';
import '../../../core/network/paged_result.dart';
import '../domain/attendance_models.dart';

class AttendanceRepository {
  final ApiClient _apiClient;

  AttendanceRepository({required ApiClient apiClient}) : _apiClient = apiClient;

  Future<AttendanceRecord> checkInWithQr({
    required String qrToken,
    required String branchId,
    String? notes,
  }) {
    return _apiClient.postData<AttendanceRecord>(
      '/attendance/check-in/qr',
      data: {
        'qrToken': qrToken.trim(),
        'branchId': branchId,
        if (notes != null && notes.isNotEmpty) 'notes': notes,
      },
      parser: (data) =>
          AttendanceRecord.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<AttendanceRecord> checkInManual({
    required String customerId,
    required String branchId,
    String? notes,
  }) {
    return _apiClient.postData<AttendanceRecord>(
      '/attendance/check-in/manual',
      data: {
        'customerId': customerId,
        'branchId': branchId,
        if (notes != null && notes.isNotEmpty) 'notes': notes,
      },
      parser: (data) =>
          AttendanceRecord.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<AttendanceRecord> checkOut(String attendanceId) {
    return _apiClient.postData<AttendanceRecord>(
      '/attendance/$attendanceId/check-out',
      parser: (data) =>
          AttendanceRecord.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<AttendanceRecord> checkOutByQr(String qrToken) {
    return _apiClient.postData<AttendanceRecord>(
      '/attendance/check-out/qr',
      queryParameters: {'qrToken': qrToken.trim()},
      parser: (data) =>
          AttendanceRecord.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<List<AttendanceRecord>> getLiveAttendees({String? branchId}) {
    return _apiClient.getData<List<AttendanceRecord>>(
      '/attendance/live',
      queryParameters: branchId != null ? {'branchId': branchId} : null,
      parser: (data) {
        final list = data as List<dynamic>? ?? const [];
        return list
            .whereType<Map<String, dynamic>>()
            .map(AttendanceRecord.fromJson)
            .toList();
      },
    );
  }

  Future<BranchOccupancy> getBranchOccupancy(String branchId) {
    return _apiClient.getData<BranchOccupancy>(
      '/attendance/occupancy/$branchId',
      parser: (data) =>
          BranchOccupancy.fromJson(Map<String, dynamic>.from(data as Map)),
    );
  }

  Future<PagedResult<AttendanceRecord>> searchAttendance({
    String? customerId,
    String? branchId,
    String? status,
    int page = 0,
    int size = 20,
  }) {
    final params = <String, dynamic>{
      'page': page,
      'size': size,
      if (customerId != null && customerId.isNotEmpty) 'customerId': customerId,
      if (branchId != null && branchId.isNotEmpty) 'branchId': branchId,
      if (status != null && status.isNotEmpty) 'status': status,
    };

    return _apiClient.getData<PagedResult<AttendanceRecord>>(
      '/attendance/history',
      queryParameters: params,
      parser: (data) => PagedResult.fromJson(
        Map<String, dynamic>.from(data as Map),
        AttendanceRecord.fromJson,
      ),
    );
  }
}
