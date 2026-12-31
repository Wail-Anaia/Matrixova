import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'core/config/app_config.dart';
import 'core/network/api_client.dart';
import 'core/storage/preferences_service.dart';
import 'core/storage/secure_storage_service.dart';
import 'core/theme/app_theme.dart';
import 'features/attendance/data/attendance_repository.dart';
import 'features/attendance/data/offline_attendance_queue.dart';
import 'features/attendance/presentation/attendance_controller.dart';
import 'features/auth/data/auth_repository.dart';
import 'features/auth/presentation/auth_controller.dart';
import 'features/auth/presentation/login_screen.dart';
import 'features/member_pass/data/customer_repository.dart';
import 'features/member_pass/presentation/passport_controller.dart';
import 'features/organization/data/organization_repository.dart';
import 'features/organization/presentation/org_branch_controller.dart';
import 'features/payments/data/billing_repository.dart';
import 'features/payments/presentation/billing_controller.dart';
import 'features/shell/presentation/adaptive_shell.dart';
import 'features/subscriptions/data/subscription_repository.dart';
import 'l10n/app_localizations.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const MatrixovaApp());
}

class MatrixovaApp extends StatefulWidget {
  final AuthController? authControllerOverride;
  final OrgBranchController? orgBranchControllerOverride;
  final AttendanceController? attendanceControllerOverride;
  final PassportController? passportControllerOverride;
  final BillingController? billingControllerOverride;
  final Locale initialLocale;
  final bool skipAutoInitialize;

  const MatrixovaApp({
    super.key,
    this.authControllerOverride,
    this.orgBranchControllerOverride,
    this.attendanceControllerOverride,
    this.passportControllerOverride,
    this.billingControllerOverride,
    this.initialLocale = const Locale('en'),
    this.skipAutoInitialize = false,
  });

  @override
  State<MatrixovaApp> createState() => _MatrixovaAppState();
}

class _MatrixovaAppState extends State<MatrixovaApp> {
  late Locale _locale;
  late final PreferencesService _preferences;
  late final SecureStorageService _secureStorage;
  late final ApiClient _apiClient;

  late final AuthController _authController;
  late final OrgBranchController _orgBranchController;
  late final AttendanceController _attendanceController;
  late final PassportController _passportController;
  late final BillingController _billingController;

  @override
  void initState() {
    super.initState();
    _locale = widget.initialLocale;
    _preferences = PreferencesService();
    _secureStorage = SecureStorageService();
    _apiClient = ApiClient(
      baseUrl: AppConfig.defaultBaseUrl,
      storage: _secureStorage,
    );

    final authRepo = AuthRepository(
      apiClient: _apiClient,
      storage: _secureStorage,
    );
    final orgRepo = OrganizationRepository(apiClient: _apiClient);
    final customerRepo = CustomerRepository(
      apiClient: _apiClient,
      storage: _secureStorage,
    );
    final subRepo = SubscriptionRepository(apiClient: _apiClient);
    final billingRepo = BillingRepository(apiClient: _apiClient);
    final attendanceRepo = AttendanceRepository(apiClient: _apiClient);
    final offlineQueue = OfflineAttendanceQueue(
      storage: _secureStorage,
      attendanceRepository: attendanceRepo,
    );

    _authController = widget.authControllerOverride ??
        AuthController(
          authRepository: authRepo,
          preferences: _preferences,
          apiClient: _apiClient,
        );
    _orgBranchController = widget.orgBranchControllerOverride ??
        OrgBranchController(
          repository: orgRepo,
          preferences: _preferences,
        );
    _attendanceController = widget.attendanceControllerOverride ??
        AttendanceController(
          repository: attendanceRepo,
          offlineQueue: offlineQueue,
        );
    _passportController = widget.passportControllerOverride ??
        PassportController(
          customerRepository: customerRepo,
          subscriptionRepository: subRepo,
          attendanceRepository: attendanceRepo,
        );
    _billingController = widget.billingControllerOverride ??
        BillingController(repository: billingRepo);

    if (!widget.skipAutoInitialize) {
      _initializeAsync();
    }
  }

  Future<void> _initializeAsync() async {
    final savedLocale = await _preferences.getLocaleCode();
    if (mounted) {
      setState(() {
        _locale = Locale(savedLocale);
      });
    }
    await _authController.initialize();
  }

  Future<void> _changeLocale(Locale locale) async {
    setState(() {
      _locale = locale;
    });
    await _preferences.setLocaleCode(locale.languageCode);
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Matrixova',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.darkTheme,
      locale: _locale,
      supportedLocales: const [
        Locale('en'),
        Locale('fr'),
        Locale('ar'),
      ],
      localizationsDelegates: const [
        AppLocalizations.delegate,
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      home: ListenableBuilder(
        listenable: _authController,
        builder: (context, _) {
          switch (_authController.status) {
            case AuthStatus.uninitialized:
              return const Scaffold(
                body: Center(child: CircularProgressIndicator()),
              );
            case AuthStatus.unauthenticated:
            case AuthStatus.lockedBiometric:
              return LoginScreen(
                authController: _authController,
                initialApiBaseUrl: _apiClient.baseUrl,
                currentLocale: _locale,
                onLocaleChanged: _changeLocale,
              );
            case AuthStatus.authenticated:
              return AdaptiveShell(
                authController: _authController,
                orgBranchController: _orgBranchController,
                attendanceController: _attendanceController,
                passportController: _passportController,
                billingController: _billingController,
                currentLocale: _locale,
                onLocaleChanged: _changeLocale,
                serverBaseUrl: _apiClient.baseUrl,
              );
          }
        },
      ),
    );
  }
}
