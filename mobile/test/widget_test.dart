import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:matrixova_mobile/core/network/api_client.dart';
import 'package:matrixova_mobile/core/network/paged_result.dart';
import 'package:matrixova_mobile/core/storage/preferences_service.dart';
import 'package:matrixova_mobile/core/storage/secure_storage_service.dart';
import 'package:matrixova_mobile/features/attendance/data/attendance_repository.dart';
import 'package:matrixova_mobile/features/attendance/data/offline_attendance_queue.dart';
import 'package:matrixova_mobile/features/attendance/domain/attendance_models.dart';
import 'package:matrixova_mobile/features/attendance/presentation/attendance_controller.dart';
import 'package:matrixova_mobile/features/auth/data/auth_repository.dart';
import 'package:matrixova_mobile/features/auth/domain/auth_models.dart';
import 'package:matrixova_mobile/features/auth/presentation/auth_controller.dart';
import 'package:matrixova_mobile/features/member_pass/data/customer_repository.dart';
import 'package:matrixova_mobile/features/member_pass/domain/customer_models.dart';
import 'package:matrixova_mobile/features/member_pass/presentation/passport_controller.dart';
import 'package:matrixova_mobile/features/organization/data/organization_repository.dart';
import 'package:matrixova_mobile/features/organization/domain/branch_model.dart';
import 'package:matrixova_mobile/features/organization/presentation/org_branch_controller.dart';
import 'package:matrixova_mobile/features/payments/data/billing_repository.dart';
import 'package:matrixova_mobile/features/payments/domain/billing_models.dart';
import 'package:matrixova_mobile/features/payments/presentation/billing_controller.dart';
import 'package:matrixova_mobile/features/subscriptions/data/subscription_repository.dart';
import 'package:matrixova_mobile/features/subscriptions/domain/subscription_models.dart';
import 'package:matrixova_mobile/main.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'api_client_test.dart';

class _StubBiometricAuth implements BiometricAuthenticator {
  @override
  Future<bool> authenticate(String reason) async => true;

  @override
  Future<bool> isSupported() async => false;
}

class _FakeAuthRepo extends AuthRepository {
  _FakeAuthRepo(ApiClient client, SecureStorageService store)
      : super(apiClient: client, storage: store);

  @override
  Future<bool> hasStoredSession() async => false;
}

class _AuthenticatedAuthRepo extends AuthRepository {
  _AuthenticatedAuthRepo(SecureStorageService store, ApiClient client)
      : super(apiClient: client, storage: store);

  @override
  Future<bool> hasStoredSession() async => true;

  @override
  Future<AuthSession> fetchCurrentSession() async {
    return const AuthSession(
      user: UserModel(
        id: 'u-1',
        email: 'operator@matrixova.io',
        firstName: 'Nadia',
        lastName: 'Admin',
      ),
      activeOrganization: OrganizationModel(
        id: 'org-1',
        name: 'Olympia Athletic',
        slug: 'olympia',
        currency: 'USD',
        timezone: 'UTC',
        locale: 'en',
        status: 'ACTIVE',
      ),
      memberships: [
        MembershipModel(
          id: 'm-1',
          organizationId: 'org-1',
          organizationName: 'Olympia Athletic',
          organizationSlug: 'olympia',
          isOwner: true,
          status: 'ACTIVE',
          roles: {'ORGANIZATION_OWNER'},
          permissions: {'ATTENDANCE_CHECKIN', 'ATTENDANCE_VIEW'},
        ),
      ],
    );
  }
}

class _FakeOrgRepo extends OrganizationRepository {
  _FakeOrgRepo(ApiClient client) : super(apiClient: client);

  @override
  Future<List<BranchModel>> fetchBranches() async => const [
        BranchModel(
          id: 'b-1',
          organizationId: 'org-1',
          name: 'Downtown Club',
          code: 'DT_01',
          capacity: 80,
          isActive: true,
        ),
      ];
}

class _FakeAttendanceRepo extends AttendanceRepository {
  _FakeAttendanceRepo(ApiClient client) : super(apiClient: client);

  @override
  Future<BranchOccupancy> getBranchOccupancy(String branchId) async =>
      const BranchOccupancy(
        branchId: 'b-1',
        branchName: 'Downtown Club',
        branchCode: 'DT_01',
        capacity: 80,
        currentOccupancy: 12,
        occupancyRatePercentage: 15.0,
        isCapacityExceeded: false,
      );

  @override
  Future<List<AttendanceRecord>> getLiveAttendees({String? branchId}) async =>
      const [];

  @override
  Future<PagedResult<AttendanceRecord>> searchAttendance({
    String? customerId,
    String? branchId,
    String? status,
    int page = 0,
    int size = 20,
  }) async =>
      const PagedResult(
        items: [],
        page: 0,
        size: 20,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        hasPrevious: false,
      );
}

class _FakeCustomerRepo extends CustomerRepository {
  _FakeCustomerRepo(ApiClient client, SecureStorageService storage)
      : super(apiClient: client, storage: storage);

  @override
  Future<PagedResult<CustomerSummary>> searchCustomers({
    String? query,
    String? status,
    String? branchId,
    int page = 0,
    int size = 25,
  }) async =>
      const PagedResult(
        items: [],
        page: 0,
        size: 25,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        hasPrevious: false,
      );
}

class _FakeSubRepo extends SubscriptionRepository {
  _FakeSubRepo(ApiClient client) : super(apiClient: client);

  @override
  Future<PagedResult<SubscriptionSummary>> searchSubscriptions({
    String? customerId,
    String? status,
    int page = 0,
    int size = 20,
  }) async =>
      const PagedResult(
        items: [],
        page: 0,
        size: 20,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        hasPrevious: false,
      );
}

class _FakeBillingRepo extends BillingRepository {
  _FakeBillingRepo(ApiClient client) : super(apiClient: client);

  @override
  Future<PagedResult<InvoiceModel>> searchInvoices({
    String? customerId,
    String? status,
    String? query,
    int page = 0,
    int size = 25,
  }) async =>
      const PagedResult(
        items: [],
        page: 0,
        size: 25,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        hasPrevious: false,
      );

  @override
  Future<PagedResult<PaymentModel>> searchPayments({
    String? customerId,
    String? invoiceId,
    String? status,
    int page = 0,
    int size = 25,
  }) async =>
      const PagedResult(
        items: [],
        page: 0,
        size: 25,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        hasPrevious: false,
      );
}

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  testWidgets('Login screen renders in English LTR and switches to Arabic RTL',
      (WidgetTester tester) async {
    final store = SecureStorageService(store: InMemorySecureStore());
    final prefs = PreferencesService();
    final apiClient = ApiClient(
      baseUrl: 'http://localhost:8080/api/v1',
      storage: store,
    );
    final authRepo = _FakeAuthRepo(apiClient, store);
    final authCtrl = AuthController(
      authRepository: authRepo,
      preferences: prefs,
      apiClient: apiClient,
      biometricAuthenticator: _StubBiometricAuth(),
    );
    await authCtrl.initialize();

    await tester.pumpWidget(
      MatrixovaApp(
        authControllerOverride: authCtrl,
        skipAutoInitialize: true,
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Matrixova Access'), findsOneWidget);
    expect(find.text('Sign In'), findsOneWidget);

    await tester.tap(find.byIcon(Icons.language));
    await tester.pumpAndSettle();
    await tester.tap(find.text('العربية (RTL)'));
    await tester.pumpAndSettle();

    expect(find.text('تسجيل الدخول'), findsOneWidget);
    final dirWidget = tester.widget<Directionality>(
      find.byType(Directionality).first,
    );
    expect(dirWidget.textDirection, TextDirection.rtl);
  });

  testWidgets('AdaptiveShell switches between NavigationBar (phone) and NavigationRail (tablet)',
      (WidgetTester tester) async {
    final store = SecureStorageService(store: InMemorySecureStore());
    final prefs = PreferencesService();
    final apiClient = ApiClient(
      baseUrl: 'http://localhost:8080/api/v1',
      storage: store,
    );
    final authCtrl = AuthController(
      authRepository: _AuthenticatedAuthRepo(store, apiClient),
      preferences: prefs,
      apiClient: apiClient,
      biometricAuthenticator: _StubBiometricAuth(),
    );
    await authCtrl.initialize();

    final orgBranchCtrl = OrgBranchController(
      repository: _FakeOrgRepo(apiClient),
      preferences: prefs,
    );
    final attRepo = _FakeAttendanceRepo(apiClient);
    final attCtrl = AttendanceController(
      repository: attRepo,
      offlineQueue: OfflineAttendanceQueue(
        storage: store,
        attendanceRepository: attRepo,
      ),
    );
    final passportCtrl = PassportController(
      customerRepository: _FakeCustomerRepo(apiClient, store),
      subscriptionRepository: _FakeSubRepo(apiClient),
      attendanceRepository: attRepo,
    );
    final billingCtrl = BillingController(
      repository: _FakeBillingRepo(apiClient),
    );

    // Phone width (<600dp)
    tester.view.physicalSize = const Size(420, 840);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);

    await tester.pumpWidget(
      MatrixovaApp(
        authControllerOverride: authCtrl,
        orgBranchControllerOverride: orgBranchCtrl,
        attendanceControllerOverride: attCtrl,
        passportControllerOverride: passportCtrl,
        billingControllerOverride: billingCtrl,
        skipAutoInitialize: true,
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byType(NavigationBar), findsOneWidget);
    expect(find.byType(NavigationRail), findsNothing);
    expect(find.text('12 / 80'), findsOneWidget);

    // Tablet width (>=600dp)
    tester.view.physicalSize = const Size(960, 800);
    await tester.pumpAndSettle();

    expect(find.byType(NavigationRail), findsOneWidget);
    expect(find.byType(NavigationBar), findsNothing);
  });
}
