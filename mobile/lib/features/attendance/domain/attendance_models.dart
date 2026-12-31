class AttendanceRecord {
  final String id;
  final String organizationId;
  final String branchId;
  final String? branchName;
  final String customerId;
  final String? customerNumber;
  final String? customerName;
  final String? customerPhotoUrl;
  final String? subscriptionId;
  final String? planName;
  final DateTime checkInTime;
  final DateTime? checkOutTime;
  final String method;
  final String status;
  final String? rejectionReason;
  final bool isOpen;

  const AttendanceRecord({
    required this.id,
    required this.organizationId,
    required this.branchId,
    this.branchName,
    required this.customerId,
    this.customerNumber,
    this.customerName,
    this.customerPhotoUrl,
    this.subscriptionId,
    this.planName,
    required this.checkInTime,
    this.checkOutTime,
    required this.method,
    required this.status,
    this.rejectionReason,
    required this.isOpen,
  });

  factory AttendanceRecord.fromJson(Map<String, dynamic> json) {
    final inRaw = json['checkInTime']?.toString();
    final outRaw = json['checkOutTime']?.toString();
    return AttendanceRecord(
      id: json['id']?.toString() ?? '',
      organizationId: json['organizationId']?.toString() ?? '',
      branchId: json['branchId']?.toString() ?? '',
      branchName: json['branchName']?.toString(),
      customerId: json['customerId']?.toString() ?? '',
      customerNumber: json['customerNumber']?.toString(),
      customerName: json['customerName']?.toString(),
      customerPhotoUrl: json['customerPhotoUrl']?.toString(),
      subscriptionId: json['subscriptionId']?.toString(),
      planName: json['planName']?.toString(),
      checkInTime:
          (inRaw != null ? DateTime.tryParse(inRaw) : null) ?? DateTime.now(),
      checkOutTime: outRaw != null ? DateTime.tryParse(outRaw) : null,
      method: json['method']?.toString() ?? 'QR_CODE',
      status: json['status']?.toString() ?? 'APPROVED',
      rejectionReason: json['rejectionReason']?.toString(),
      isOpen: (json['isOpen'] as bool?) ?? (json['open'] as bool?) ?? false,
    );
  }
}

class BranchOccupancy {
  final String branchId;
  final String branchName;
  final String branchCode;
  final int capacity;
  final int currentOccupancy;
  final double occupancyRatePercentage;
  final bool isCapacityExceeded;

  const BranchOccupancy({
    required this.branchId,
    required this.branchName,
    required this.branchCode,
    required this.capacity,
    required this.currentOccupancy,
    required this.occupancyRatePercentage,
    required this.isCapacityExceeded,
  });

  factory BranchOccupancy.fromJson(Map<String, dynamic> json) {
    return BranchOccupancy(
      branchId: json['branchId']?.toString() ?? '',
      branchName: json['branchName']?.toString() ?? '',
      branchCode: json['branchCode']?.toString() ?? '',
      capacity: (json['capacity'] as num?)?.toInt() ?? 0,
      currentOccupancy: (json['currentOccupancy'] as num?)?.toInt() ?? 0,
      occupancyRatePercentage:
          (json['occupancyRatePercentage'] as num?)?.toDouble() ?? 0.0,
      isCapacityExceeded: (json['isCapacityExceeded'] as bool?) ??
          (json['capacityExceeded'] as bool?) ??
          false,
    );
  }
}

enum QueuedAttendanceAction {
  qrCheckIn,
  manualCheckIn,
  checkOutById,
  checkOutByQr,
}

enum QueuedEventStatus {
  pendingSync,
  syncing,
  synced,
  failed,
}

class QueuedAttendanceEvent {
  final String clientEventId;
  final QueuedAttendanceAction action;
  final String branchId;
  final String? qrToken;
  final String? customerId;
  final String? attendanceId;
  final DateTime queuedAt;
  final QueuedEventStatus status;
  final int retryCount;
  final String? lastError;
  final String? serverStatus;

  const QueuedAttendanceEvent({
    required this.clientEventId,
    required this.action,
    required this.branchId,
    this.qrToken,
    this.customerId,
    this.attendanceId,
    required this.queuedAt,
    this.status = QueuedEventStatus.pendingSync,
    this.retryCount = 0,
    this.lastError,
    this.serverStatus,
  });

  QueuedAttendanceEvent copyWith({
    QueuedEventStatus? status,
    int? retryCount,
    String? lastError,
    String? serverStatus,
    bool clearError = false,
  }) {
    return QueuedAttendanceEvent(
      clientEventId: clientEventId,
      action: action,
      branchId: branchId,
      qrToken: qrToken,
      customerId: customerId,
      attendanceId: attendanceId,
      queuedAt: queuedAt,
      status: status ?? this.status,
      retryCount: retryCount ?? this.retryCount,
      lastError: clearError ? null : (lastError ?? this.lastError),
      serverStatus: serverStatus ?? this.serverStatus,
    );
  }

  Map<String, dynamic> toJson() => {
        'clientEventId': clientEventId,
        'action': action.name,
        'branchId': branchId,
        'qrToken': qrToken,
        'customerId': customerId,
        'attendanceId': attendanceId,
        'queuedAt': queuedAt.toUtc().toIso8601String(),
        'status': status.name,
        'retryCount': retryCount,
        'lastError': lastError,
        'serverStatus': serverStatus,
      };

  factory QueuedAttendanceEvent.fromJson(Map<String, dynamic> json) {
    final actionName = json['action']?.toString() ?? 'qrCheckIn';
    final statusName = json['status']?.toString() ?? 'pendingSync';
    return QueuedAttendanceEvent(
      clientEventId: json['clientEventId']?.toString() ?? '',
      action: QueuedAttendanceAction.values.firstWhere(
        (e) => e.name == actionName,
        orElse: () => QueuedAttendanceAction.qrCheckIn,
      ),
      branchId: json['branchId']?.toString() ?? '',
      qrToken: json['qrToken']?.toString(),
      customerId: json['customerId']?.toString(),
      attendanceId: json['attendanceId']?.toString(),
      queuedAt: DateTime.tryParse(json['queuedAt']?.toString() ?? '') ??
          DateTime.now(),
      status: QueuedEventStatus.values.firstWhere(
        (e) => e.name == statusName,
        orElse: () => QueuedEventStatus.pendingSync,
      ),
      retryCount: (json['retryCount'] as num?)?.toInt() ?? 0,
      lastError: json['lastError']?.toString(),
      serverStatus: json['serverStatus']?.toString(),
    );
  }
}
