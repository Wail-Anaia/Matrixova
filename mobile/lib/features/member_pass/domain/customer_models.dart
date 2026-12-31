class CustomerSummary {
  final String id;
  final String organizationId;
  final String? branchId;
  final String? branchName;
  final String customerNumber;
  final String firstName;
  final String lastName;
  final String? displayName;
  final String? email;
  final String? phone;
  final String? photoUrl;
  final String status;

  const CustomerSummary({
    required this.id,
    required this.organizationId,
    this.branchId,
    this.branchName,
    required this.customerNumber,
    required this.firstName,
    required this.lastName,
    this.displayName,
    this.email,
    this.phone,
    this.photoUrl,
    required this.status,
  });

  String get fullName =>
      (displayName != null && displayName!.trim().isNotEmpty)
          ? displayName!
          : '$firstName $lastName'.trim();

  factory CustomerSummary.fromJson(Map<String, dynamic> json) {
    return CustomerSummary(
      id: json['id']?.toString() ?? '',
      organizationId: json['organizationId']?.toString() ?? '',
      branchId: json['branchId']?.toString(),
      branchName: json['branchName']?.toString(),
      customerNumber: json['customerNumber']?.toString() ?? '',
      firstName: json['firstName']?.toString() ?? '',
      lastName: json['lastName']?.toString() ?? '',
      displayName: json['displayName']?.toString(),
      email: json['email']?.toString(),
      phone: json['phone']?.toString(),
      photoUrl: json['photoUrl']?.toString(),
      status: json['status']?.toString() ?? 'ACTIVE',
    );
  }
}

class CustomerProfile extends CustomerSummary {
  final String? gender;
  final String? dateOfBirth;
  final String? emergencyContactName;
  final String? emergencyContactPhone;
  final String? notes;

  const CustomerProfile({
    required super.id,
    required super.organizationId,
    super.branchId,
    super.branchName,
    required super.customerNumber,
    required super.firstName,
    required super.lastName,
    super.displayName,
    super.email,
    super.phone,
    super.photoUrl,
    required super.status,
    this.gender,
    this.dateOfBirth,
    this.emergencyContactName,
    this.emergencyContactPhone,
    this.notes,
  });

  factory CustomerProfile.fromJson(Map<String, dynamic> json) {
    return CustomerProfile(
      id: json['id']?.toString() ?? '',
      organizationId: json['organizationId']?.toString() ?? '',
      branchId: json['branchId']?.toString(),
      branchName: json['branchName']?.toString(),
      customerNumber: json['customerNumber']?.toString() ?? '',
      firstName: json['firstName']?.toString() ?? '',
      lastName: json['lastName']?.toString() ?? '',
      displayName: json['displayName']?.toString(),
      email: json['email']?.toString(),
      phone: json['phone']?.toString(),
      photoUrl: json['photoUrl']?.toString(),
      status: json['status']?.toString() ?? 'ACTIVE',
      gender: json['gender']?.toString(),
      dateOfBirth: json['dateOfBirth']?.toString(),
      emergencyContactName: json['emergencyContactName']?.toString(),
      emergencyContactPhone: json['emergencyContactPhone']?.toString(),
      notes: json['notes']?.toString(),
    );
  }

  Map<String, dynamic> toJson() => {
        'id': id,
        'organizationId': organizationId,
        'branchId': branchId,
        'branchName': branchName,
        'customerNumber': customerNumber,
        'firstName': firstName,
        'lastName': lastName,
        'displayName': displayName,
        'email': email,
        'phone': phone,
        'photoUrl': photoUrl,
        'status': status,
        'gender': gender,
        'dateOfBirth': dateOfBirth,
        'emergencyContactName': emergencyContactName,
        'emergencyContactPhone': emergencyContactPhone,
        'notes': notes,
      };
}

class CustomerQrCredential {
  final String customerId;
  final String customerNumber;
  final String customerName;
  final String qrToken;
  final String customerStatus;
  final DateTime? generatedAt;
  final bool isValid;

  const CustomerQrCredential({
    required this.customerId,
    required this.customerNumber,
    required this.customerName,
    required this.qrToken,
    required this.customerStatus,
    this.generatedAt,
    required this.isValid,
  });

  factory CustomerQrCredential.fromJson(Map<String, dynamic> json) {
    final generatedRaw = json['generatedAt']?.toString();
    return CustomerQrCredential(
      customerId: json['customerId']?.toString() ?? '',
      customerNumber: json['customerNumber']?.toString() ?? '',
      customerName: json['customerName']?.toString() ?? '',
      qrToken: json['qrToken']?.toString() ?? '',
      customerStatus: json['customerStatus']?.toString() ?? 'ACTIVE',
      generatedAt: generatedRaw != null ? DateTime.tryParse(generatedRaw) : null,
      isValid: (json['valid'] as bool?) ?? (json['isValid'] as bool?) ?? false,
    );
  }

  Map<String, dynamic> toJson() => {
        'customerId': customerId,
        'customerNumber': customerNumber,
        'customerName': customerName,
        'qrToken': qrToken,
        'customerStatus': customerStatus,
        'generatedAt': generatedAt?.toIso8601String(),
        'isValid': isValid,
      };
}

class TimelineEvent {
  final String eventType;
  final String title;
  final String description;
  final String? timestamp;
  final String? actorName;

  const TimelineEvent({
    required this.eventType,
    required this.title,
    required this.description,
    this.timestamp,
    this.actorName,
  });

  factory TimelineEvent.fromJson(Map<String, dynamic> json) {
    return TimelineEvent(
      eventType: json['eventType']?.toString() ?? '',
      title: json['title']?.toString() ?? '',
      description: json['description']?.toString() ?? '',
      timestamp: json['timestamp']?.toString(),
      actorName: json['actorName']?.toString(),
    );
  }

  Map<String, dynamic> toJson() => {
        'eventType': eventType,
        'title': title,
        'description': description,
        'timestamp': timestamp,
        'actorName': actorName,
      };
}

class Customer360 {
  final CustomerProfile profile;
  final CustomerQrCredential? qrCredential;
  final List<TimelineEvent> timeline;

  const Customer360({
    required this.profile,
    this.qrCredential,
    this.timeline = const [],
  });

  factory Customer360.fromJson(Map<String, dynamic> json) {
    final profileJson = json['profile'] as Map<String, dynamic>? ?? const {};
    final qrJson = json['qrCredential'] as Map<String, dynamic>?;
    final rawTimeline = json['timeline'] as List<dynamic>? ?? const [];
    return Customer360(
      profile: CustomerProfile.fromJson(profileJson),
      qrCredential: qrJson != null ? CustomerQrCredential.fromJson(qrJson) : null,
      timeline: rawTimeline
          .whereType<Map<String, dynamic>>()
          .map(TimelineEvent.fromJson)
          .toList(),
    );
  }

  Map<String, dynamic> toJson() => {
        'profile': profile.toJson(),
        'qrCredential': qrCredential?.toJson(),
        'timeline': timeline.map((e) => e.toJson()).toList(),
      };
}
