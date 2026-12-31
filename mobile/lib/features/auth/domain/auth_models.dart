class UserModel {
  final String id;
  final String email;
  final String firstName;
  final String lastName;
  final String? phone;
  final String? avatarUrl;
  final bool emailVerified;

  const UserModel({
    required this.id,
    required this.email,
    required this.firstName,
    required this.lastName,
    this.phone,
    this.avatarUrl,
    this.emailVerified = false,
  });

  String get fullName => '$firstName $lastName'.trim();

  factory UserModel.fromJson(Map<String, dynamic> json) {
    return UserModel(
      id: json['id']?.toString() ?? '',
      email: json['email']?.toString() ?? '',
      firstName: json['firstName']?.toString() ?? '',
      lastName: json['lastName']?.toString() ?? '',
      phone: json['phone']?.toString(),
      avatarUrl: json['avatarUrl']?.toString(),
      emailVerified: json['emailVerified'] as bool? ?? false,
    );
  }
}

class OrganizationModel {
  final String id;
  final String name;
  final String slug;
  final String currency;
  final String timezone;
  final String locale;
  final String? logoUrl;
  final String status;

  const OrganizationModel({
    required this.id,
    required this.name,
    required this.slug,
    required this.currency,
    required this.timezone,
    required this.locale,
    this.logoUrl,
    required this.status,
  });

  factory OrganizationModel.fromJson(Map<String, dynamic> json) {
    return OrganizationModel(
      id: json['id']?.toString() ?? '',
      name: json['name']?.toString() ?? '',
      slug: json['slug']?.toString() ?? '',
      currency: json['currency']?.toString() ?? 'USD',
      timezone: json['timezone']?.toString() ?? 'UTC',
      locale: json['locale']?.toString() ?? 'en',
      logoUrl: json['logoUrl']?.toString(),
      status: json['status']?.toString() ?? 'ACTIVE',
    );
  }
}

class MembershipModel {
  final String id;
  final String organizationId;
  final String organizationName;
  final String organizationSlug;
  final bool isOwner;
  final String status;
  final Set<String> roles;
  final Set<String> permissions;

  const MembershipModel({
    required this.id,
    required this.organizationId,
    required this.organizationName,
    required this.organizationSlug,
    required this.isOwner,
    required this.status,
    required this.roles,
    required this.permissions,
  });

  bool hasPermission(String code) =>
      isOwner || roles.contains('ORGANIZATION_OWNER') || permissions.contains(code);

  factory MembershipModel.fromJson(Map<String, dynamic> json) {
    final rawRoles = json['roles'] as List<dynamic>? ?? const [];
    final rawPerms = json['permissions'] as List<dynamic>? ?? const [];
    return MembershipModel(
      id: json['id']?.toString() ?? '',
      organizationId: json['organizationId']?.toString() ?? '',
      organizationName: json['organizationName']?.toString() ?? '',
      organizationSlug: json['organizationSlug']?.toString() ?? '',
      isOwner: json['isOwner'] as bool? ?? false,
      status: json['status']?.toString() ?? 'ACTIVE',
      roles: rawRoles.map((e) => e.toString()).toSet(),
      permissions: rawPerms.map((e) => e.toString()).toSet(),
    );
  }
}

class AuthSession {
  final UserModel user;
  final OrganizationModel? activeOrganization;
  final List<MembershipModel> memberships;

  const AuthSession({
    required this.user,
    required this.activeOrganization,
    required this.memberships,
  });

  MembershipModel? get activeMembership {
    final orgId = activeOrganization?.id;
    if (orgId == null) return memberships.isNotEmpty ? memberships.first : null;
    for (final m in memberships) {
      if (m.organizationId == orgId) return m;
    }
    return memberships.isNotEmpty ? memberships.first : null;
  }

  factory AuthSession.fromJson(Map<String, dynamic> json) {
    final userJson = json['user'] as Map<String, dynamic>? ?? const {};
    final orgJson = json['activeOrganization'] as Map<String, dynamic>?;
    final rawMemberships = json['memberships'] as List<dynamic>? ?? const [];
    return AuthSession(
      user: UserModel.fromJson(userJson),
      activeOrganization:
          orgJson != null ? OrganizationModel.fromJson(orgJson) : null,
      memberships: rawMemberships
          .whereType<Map<String, dynamic>>()
          .map(MembershipModel.fromJson)
          .toList(),
    );
  }
}
