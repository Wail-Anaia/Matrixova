import 'package:flutter/material.dart';
import '../../../core/theme/app_colors.dart';
import '../../../l10n/app_localizations.dart';
import '../../auth/presentation/auth_controller.dart';
import '../../organization/presentation/org_branch_controller.dart';

class SettingsScreen extends StatelessWidget {
  final AuthController authController;
  final OrgBranchController orgBranchController;
  final Locale currentLocale;
  final ValueChanged<Locale> onLocaleChanged;
  final String serverBaseUrl;
  final Future<void> Function(String orgId) onOrganizationSwitched;
  final Future<void> Function(String branchId) onBranchSelected;

  const SettingsScreen({
    super.key,
    required this.authController,
    required this.orgBranchController,
    required this.currentLocale,
    required this.onLocaleChanged,
    required this.serverBaseUrl,
    required this.onOrganizationSwitched,
    required this.onBranchSelected,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return ListenableBuilder(
      listenable: Listenable.merge([authController, orgBranchController]),
      builder: (context, _) {
        final session = authController.session;
        final memberships = session?.memberships ?? const [];
        final activeOrgId = session?.activeOrganization?.id;
        final branches = orgBranchController.branches;
        final activeBranchId = orgBranchController.activeBranchId;

        return Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 720),
            child: ListView(
              padding: const EdgeInsets.all(16),
              children: [
                Text(
                  l10n.settingsTitle,
                  style: Theme.of(context)
                      .textTheme
                      .titleLarge
                      ?.copyWith(fontWeight: FontWeight.bold),
                ),
                const SizedBox(height: 16),
                if (session != null)
                  Card(
                    child: ListTile(
                      leading: const CircleAvatar(
                        backgroundColor: AppColors.surfaceElevatedDark,
                        child: Icon(Icons.person, color: AppColors.brandPrimary),
                      ),
                      title: Text(session.user.fullName),
                      subtitle: Text(session.user.email),
                    ),
                  ),
                const SizedBox(height: 12),
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          l10n.activeOrganization,
                          style: const TextStyle(
                            color: AppColors.textSecondary,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        const SizedBox(height: 8),
                        if (memberships.isNotEmpty)
                          DropdownButtonFormField<String>(
                            initialValue: activeOrgId,
                            items: memberships
                                .map(
                                  (m) => DropdownMenuItem<String>(
                                    value: m.organizationId,
                                    child: Text(m.organizationName),
                                  ),
                                )
                                .toList(),
                            onChanged: (val) {
                              if (val != null && val != activeOrgId) {
                                onOrganizationSwitched(val);
                              }
                            },
                          ),
                        const SizedBox(height: 16),
                        Text(
                          l10n.activeBranch,
                          style: const TextStyle(
                            color: AppColors.textSecondary,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        const SizedBox(height: 8),
                        if (branches.isEmpty)
                          Text(
                            l10n.noBranchesAvailable,
                            style: const TextStyle(color: AppColors.textMuted),
                          )
                        else
                          DropdownButtonFormField<String>(
                            initialValue: activeBranchId,
                            items: branches
                                .map(
                                  (b) => DropdownMenuItem<String>(
                                    value: b.id,
                                    child: Text('${b.name} (${b.code})'),
                                  ),
                                )
                                .toList(),
                            onChanged: (val) {
                              if (val != null) {
                                onBranchSelected(val);
                              }
                            },
                          ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          l10n.languageLabel,
                          style: const TextStyle(
                            color: AppColors.textSecondary,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        const SizedBox(height: 8),
                        SegmentedButton<String>(
                          segments: [
                            ButtonSegment(
                              value: 'en',
                              label: Text(l10n.englishLtr),
                            ),
                            ButtonSegment(
                              value: 'fr',
                              label: Text(l10n.frenchLtr),
                            ),
                            ButtonSegment(
                              value: 'ar',
                              label: Text(l10n.arabicRtl),
                            ),
                          ],
                          selected: {currentLocale.languageCode},
                          onSelectionChanged: (set) {
                            if (set.isNotEmpty) {
                              onLocaleChanged(Locale(set.first));
                            }
                          },
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                Card(
                  child: SwitchListTile(
                    title: Text(l10n.biometricLockLabel),
                    subtitle: Text(l10n.biometricLockSubtitle),
                    value: authController.biometricEnabled,
                    onChanged: authController.biometricSupported
                        ? authController.setBiometricEnabled
                        : null,
                  ),
                ),
                const SizedBox(height: 12),
                Card(
                  child: ListTile(
                    leading: const Icon(Icons.dns_outlined),
                    title: Text(l10n.serverUrlLabel),
                    subtitle: Text(serverBaseUrl),
                  ),
                ),
                const SizedBox(height: 16),
                Text(
                  l10n.securityNotice,
                  style: const TextStyle(
                    color: AppColors.textMuted,
                    fontSize: 12,
                  ),
                ),
                const SizedBox(height: 16),
                FilledButton.tonalIcon(
                  onPressed: authController.logout,
                  icon: const Icon(Icons.logout, color: AppColors.statusDanger),
                  label: Text(
                    l10n.logoutButton,
                    style: const TextStyle(color: AppColors.statusDanger),
                  ),
                ),
              ],
            ),
          ),
        );
      },
    );
  }
}
