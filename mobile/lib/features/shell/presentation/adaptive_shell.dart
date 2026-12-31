import 'package:flutter/material.dart';
import '../../../core/config/app_config.dart';
import '../../../core/theme/app_colors.dart';
import '../../../l10n/app_localizations.dart';
import '../../attendance/presentation/attendance_controller.dart';
import '../../attendance/presentation/dashboard_screen.dart';
import '../../auth/presentation/auth_controller.dart';
import '../../member_pass/presentation/member_passport_screen.dart';
import '../../member_pass/presentation/passport_controller.dart';
import '../../organization/presentation/org_branch_controller.dart';
import '../../payments/presentation/billing_controller.dart';
import '../../payments/presentation/billing_screen.dart';
import '../../scanner/presentation/scanner_screen.dart';
import '../../settings/presentation/settings_screen.dart';

class AdaptiveShell extends StatefulWidget {
  final AuthController authController;
  final OrgBranchController orgBranchController;
  final AttendanceController attendanceController;
  final PassportController passportController;
  final BillingController billingController;
  final Locale currentLocale;
  final ValueChanged<Locale> onLocaleChanged;
  final String serverBaseUrl;

  const AdaptiveShell({
    super.key,
    required this.authController,
    required this.orgBranchController,
    required this.attendanceController,
    required this.passportController,
    required this.billingController,
    required this.currentLocale,
    required this.onLocaleChanged,
    required this.serverBaseUrl,
  });

  @override
  State<AdaptiveShell> createState() => _AdaptiveShellState();
}

class _AdaptiveShellState extends State<AdaptiveShell> {
  int _selectedIndex = 0;

  @override
  void initState() {
    super.initState();
    _bootstrapWorkspaceData();
  }

  Future<void> _bootstrapWorkspaceData() async {
    await widget.attendanceController.initialize();
    await widget.orgBranchController.loadBranches();
    final branchId = widget.orgBranchController.activeBranchId;
    await Future.wait([
      widget.attendanceController.refreshBranchDashboard(branchId),
      widget.passportController.loadCustomers(),
      widget.billingController.loadBillingData(),
    ]);
  }

  Future<void> _handleOrganizationSwitch(String orgId) async {
    final switched = await widget.authController.switchOrganization(orgId);
    if (!switched) return;
    widget.orgBranchController.reset();
    widget.attendanceController.reset();
    widget.passportController.reset();
    widget.billingController.reset();
    await _bootstrapWorkspaceData();
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    final destinations = [
      (icon: Icons.dashboard_outlined, selected: Icons.dashboard, label: l10n.navDashboard),
      (icon: Icons.qr_code_scanner, selected: Icons.qr_code_scanner, label: l10n.navScanner),
      (icon: Icons.badge_outlined, selected: Icons.badge, label: l10n.navPassport),
      (icon: Icons.receipt_long_outlined, selected: Icons.receipt_long, label: l10n.navBilling),
      (icon: Icons.settings_outlined, selected: Icons.settings, label: l10n.navSettings),
    ];

    final pages = [
      DashboardScreen(
        attendanceController: widget.attendanceController,
        orgBranchController: widget.orgBranchController,
        onOpenScanner: () => setState(() => _selectedIndex = 1),
      ),
      ScannerScreen(
        attendanceController: widget.attendanceController,
        orgBranchController: widget.orgBranchController,
        passportController: widget.passportController,
      ),
      MemberPassportScreen(controller: widget.passportController),
      BillingScreen(controller: widget.billingController),
      SettingsScreen(
        authController: widget.authController,
        orgBranchController: widget.orgBranchController,
        currentLocale: widget.currentLocale,
        onLocaleChanged: widget.onLocaleChanged,
        serverBaseUrl: widget.serverBaseUrl,
        onOrganizationSwitched: _handleOrganizationSwitch,
        onBranchSelected: (branchId) async {
          await widget.orgBranchController.selectBranch(branchId);
          await widget.attendanceController.refreshBranchDashboard(branchId);
        },
      ),
    ];

    return LayoutBuilder(
      builder: (context, constraints) {
        final isTablet = constraints.maxWidth >= AppConfig.tabletBreakpoint;
        final activeOrgName =
            widget.authController.session?.activeOrganization?.name ??
                l10n.appTitle;

        return Scaffold(
          appBar: AppBar(
            title: Row(
              children: [
                const Icon(Icons.bolt, color: AppColors.brandPrimary, size: 22),
                const SizedBox(width: 8),
                Flexible(
                  child: Text(
                    activeOrgName,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(fontWeight: FontWeight.bold),
                  ),
                ),
              ],
            ),
            actions: [
              ListenableBuilder(
                listenable: widget.attendanceController,
                builder: (context, _) {
                  final pending = widget.attendanceController.pendingQueueCount;
                  if (pending == 0) return const SizedBox.shrink();
                  return Padding(
                    padding: const EdgeInsetsDirectional.only(end: 8),
                    child: ActionChip(
                      avatar: const Icon(
                        Icons.cloud_upload_outlined,
                        size: 16,
                        color: AppColors.statusWarning,
                      ),
                      label: Text('$pending'),
                      onPressed: () => setState(() => _selectedIndex = 1),
                    ),
                  );
                },
              ),
              IconButton(
                onPressed: _bootstrapWorkspaceData,
                tooltip: l10n.refreshAction,
                icon: const Icon(Icons.refresh),
              ),
            ],
          ),
          body: isTablet
              ? Row(
                  children: [
                    NavigationRail(
                      selectedIndex: _selectedIndex,
                      labelType: NavigationRailLabelType.all,
                      onDestinationSelected: (idx) {
                        setState(() => _selectedIndex = idx);
                      },
                      destinations: destinations
                          .map(
                            (d) => NavigationRailDestination(
                              icon: Icon(d.icon),
                              selectedIcon: Icon(d.selected),
                              label: Text(d.label),
                            ),
                          )
                          .toList(),
                    ),
                    const VerticalDivider(width: 1),
                    Expanded(child: pages[_selectedIndex]),
                  ],
                )
              : pages[_selectedIndex],
          bottomNavigationBar: isTablet
              ? null
              : NavigationBar(
                  selectedIndex: _selectedIndex,
                  onDestinationSelected: (idx) {
                    setState(() => _selectedIndex = idx);
                  },
                  destinations: destinations
                      .map(
                        (d) => NavigationDestination(
                          icon: Icon(d.icon),
                          selectedIcon: Icon(d.selected),
                          label: d.label,
                        ),
                      )
                      .toList(),
                ),
          floatingActionButton: (!isTablet && _selectedIndex == 0)
              ? FloatingActionButton(
                  onPressed: () => setState(() => _selectedIndex = 1),
                  child: const Icon(Icons.qr_code_scanner),
                )
              : null,
        );
      },
    );
  }
}
