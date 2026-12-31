class BranchModel {
  final String id;
  final String organizationId;
  final String name;
  final String code;
  final String? addressLine1;
  final String? city;
  final String? phone;
  final int capacity;
  final bool isActive;

  const BranchModel({
    required this.id,
    required this.organizationId,
    required this.name,
    required this.code,
    this.addressLine1,
    this.city,
    this.phone,
    this.capacity = 0,
    this.isActive = true,
  });

  factory BranchModel.fromJson(Map<String, dynamic> json) {
    return BranchModel(
      id: json['id']?.toString() ?? '',
      organizationId: json['organizationId']?.toString() ?? '',
      name: json['name']?.toString() ?? '',
      code: json['code']?.toString() ?? '',
      addressLine1: json['addressLine1']?.toString(),
      city: json['city']?.toString(),
      phone: json['phone']?.toString(),
      capacity: (json['capacity'] as num?)?.toInt() ?? 0,
      isActive: (json['isActive'] as bool?) ?? (json['active'] as bool?) ?? true,
    );
  }
}
