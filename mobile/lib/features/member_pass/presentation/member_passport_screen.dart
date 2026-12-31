import 'package:flutter/material.dart';
import 'package:qr_flutter/qr_flutter.dart';
import '../../../core/config/app_config.dart';
import '../../../core/theme/app_colors.dart';
import '../../../core/widgets/status_badge.dart';
import '../../../l10n/app_localizations.dart';
import '../../subscriptions/presentation/subscriptions_tab.dart';
import '../domain/customer_models.dart';
import 'passport_controller.dart';

class MemberPassportScreen extends StatefulWidget {
  final PassportController controller;

  const MemberPassportScreen({
    super.key,
    required this.controller,
  });

  @override
  State<MemberPassportScreen> createState() => _MemberPassportScreenState();
}

class _MemberPassportScreenState extends State<MemberPassportScreen> {
  final _searchCtrl = TextEditingController();

  @override
  void dispose() {
    _searchCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final ctrl = widget.controller;

        return LayoutBuilder(
          builder: (context, constraints) {
            final isWide = constraints.maxWidth >= AppConfig.tabletBreakpoint;

            if (isWide) {
              return Row(
                children: [
                  SizedBox(
                    width: 340,
                    child: _MemberDirectoryPane(
                      controller: ctrl,
                      searchController: _searchCtrl,
                      onSelect: (id) => ctrl.selectCustomer(id),
                    ),
                  ),
                  const VerticalDivider(width: 1),
                  Expanded(
                    child: _PassportDetailPane(controller: ctrl),
                  ),
                ],
              );
            }

            if (ctrl.selectedPassport != null) {
              return Column(
                children: [
                  Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 6,
                    ),
                    child: Row(
                      children: [
                        TextButton.icon(
                          onPressed: () {
                            Navigator.of(context).push(
                              MaterialPageRoute<void>(
                                builder: (_) => Scaffold(
                                  appBar: AppBar(title: Text(l10n.passportTitle)),
                                  body: _MemberDirectoryPane(
                                    controller: ctrl,
                                    searchController: _searchCtrl,
                                    onSelect: (id) {
                                      Navigator.of(context).pop();
                                      ctrl.selectCustomer(id);
                                    },
                                  ),
                                ),
                              ),
                            );
                          },
                          icon: const Icon(Icons.people_outline),
                          label: Text(l10n.searchHint),
                        ),
                      ],
                    ),
                  ),
                  Expanded(child: _PassportDetailPane(controller: ctrl)),
                ],
              );
            }

            return _MemberDirectoryPane(
              controller: ctrl,
              searchController: _searchCtrl,
              onSelect: (id) => ctrl.selectCustomer(id),
            );
          },
        );
      },
    );
  }
}

class _MemberDirectoryPane extends StatelessWidget {
  final PassportController controller;
  final TextEditingController searchController;
  final ValueChanged<String> onSelect;

  const _MemberDirectoryPane({
    required this.controller,
    required this.searchController,
    required this.onSelect,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.all(12),
          child: TextField(
            controller: searchController,
            decoration: InputDecoration(
              hintText: l10n.searchHint,
              prefixIcon: const Icon(Icons.search),
              suffixIcon: IconButton(
                icon: const Icon(Icons.refresh),
                onPressed: () =>
                    controller.loadCustomers(query: searchController.text),
              ),
            ),
            onSubmitted: (val) => controller.loadCustomers(query: val),
          ),
        ),
        if (controller.isLoadingList)
          const LinearProgressIndicator(),
        Expanded(
          child: ListView.builder(
            itemCount: controller.customers.length,
            itemBuilder: (context, index) {
              final c = controller.customers[index];
              final isSelected =
                  controller.selectedPassport?.profile.id == c.id;
              return ListTile(
                selected: isSelected,
                selectedTileColor: AppColors.brandPrimary.withValues(alpha: 0.12),
                leading: CircleAvatar(
                  backgroundColor: AppColors.surfaceElevatedDark,
                  child: Text(
                    c.fullName.isNotEmpty ? c.fullName[0].toUpperCase() : 'M',
                  ),
                ),
                title: Text(c.fullName),
                subtitle: Text(c.customerNumber),
                trailing: StatusBadge.forStatus(c.status),
                onTap: () => onSelect(c.id),
              );
            },
          ),
        ),
      ],
    );
  }
}

class _PassportDetailPane extends StatelessWidget {
  final PassportController controller;

  const _PassportDetailPane({required this.controller});

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    if (controller.isLoadingDetail) {
      return const Center(child: CircularProgressIndicator());
    }

    final passport = controller.selectedPassport;
    if (passport == null) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Text(
            l10n.noMemberSelected,
            style: const TextStyle(color: AppColors.textSecondary),
            textAlign: TextAlign.center,
          ),
        ),
      );
    }

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        _DigitalQrCard(
          passport: passport,
          isCachedOffline: controller.showingCachedOffline,
          isMutating: controller.isMutating,
          onRotateQr: () async {
            final ok = await controller.rotateQrToken();
            if (ok && context.mounted) {
              ScaffoldMessenger.of(context).showSnackBar(
                SnackBar(content: Text(l10n.qrRotatedSuccess)),
              );
            }
          },
        ),
        const SizedBox(height: 16),
        SubscriptionsTab(
          subscriptions: controller.memberSubscriptions,
          isMutating: controller.isMutating,
          onResume: (subId) => controller.resumeSubscription(subId),
          onPause: (subId, start, end, reason) => controller.pauseSubscription(
            subscriptionId: subId,
            startDate: start,
            endDate: end,
            reason: reason,
          ),
        ),
        const SizedBox(height: 16),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  l10n.attendanceHistory,
                  style: Theme.of(context)
                      .textTheme
                      .titleMedium
                      ?.copyWith(fontWeight: FontWeight.bold),
                ),
                const SizedBox(height: 10),
                if (controller.memberAttendances.isEmpty)
                  Text(
                    l10n.noAttendanceRecords,
                    style: const TextStyle(color: AppColors.textSecondary),
                  )
                else
                  ...controller.memberAttendances.take(8).map(
                        (a) => ListTile(
                          contentPadding: EdgeInsets.zero,
                          title: Text(a.branchName ?? a.branchId),
                          subtitle: Text(
                            '${a.checkInTime.toLocal()} • ${a.method}',
                          ),
                          trailing: StatusBadge.forStatus(a.status),
                        ),
                      ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}

class _DigitalQrCard extends StatelessWidget {
  final Customer360 passport;
  final bool isCachedOffline;
  final bool isMutating;
  final VoidCallback onRotateQr;

  const _DigitalQrCard({
    required this.passport,
    required this.isCachedOffline,
    required this.isMutating,
    required this.onRotateQr,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;
    final profile = passport.profile;
    final qr = passport.qrCredential;

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(20),
        child: Wrap(
          spacing: 24,
          runSpacing: 20,
          alignment: WrapAlignment.spaceBetween,
          crossAxisAlignment: WrapCrossAlignment.center,
          children: [
            ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 380),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      StatusBadge.forStatus(profile.status),
                      if (isCachedOffline) ...[
                        const SizedBox(width: 8),
                        StatusBadge(
                          label: l10n.cachedOfflineBadge,
                          color: AppColors.statusWarning,
                        ),
                      ],
                    ],
                  ),
                  const SizedBox(height: 12),
                  Text(
                    profile.fullName,
                    style: Theme.of(context)
                        .textTheme
                        .headlineSmall
                        ?.copyWith(fontWeight: FontWeight.bold),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    '${l10n.memberNumber}: ${profile.customerNumber}',
                    style: const TextStyle(color: AppColors.textSecondary),
                  ),
                  if (profile.branchName != null)
                    Text(
                      '${l10n.branchLabel}: ${profile.branchName}',
                      style: const TextStyle(color: AppColors.textSecondary),
                    ),
                  if (profile.email != null)
                    Text(
                      profile.email!,
                      style: const TextStyle(color: AppColors.textMuted),
                    ),
                  const SizedBox(height: 14),
                  if (qr != null)
                    OutlinedButton.icon(
                      onPressed: isMutating ? null : onRotateQr,
                      icon: const Icon(Icons.autorenew, size: 18),
                      label: Text(l10n.rotateQrButton),
                    ),
                ],
              ),
            ),
            if (qr != null && qr.qrToken.isNotEmpty)
              Column(
                children: [
                  Container(
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(14),
                    ),
                    child: QrImageView(
                      data: qr.qrToken,
                      version: QrVersions.auto,
                      size: 164,
                      backgroundColor: Colors.white,
                    ),
                  ),
                  const SizedBox(height: 8),
                  StatusBadge(
                    label: qr.isValid ? l10n.qrPassValid : l10n.qrPassInvalid,
                    color: qr.isValid
                        ? AppColors.statusSuccess
                        : AppColors.statusDanger,
                  ),
                ],
              ),
          ],
        ),
      ),
    );
  }
}
