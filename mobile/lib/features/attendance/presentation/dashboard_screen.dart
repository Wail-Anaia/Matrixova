import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import '../../../core/config/app_config.dart';
import '../../../core/theme/app_colors.dart';
import '../../../core/widgets/status_badge.dart';
import '../../../l10n/app_localizations.dart';
import '../../organization/presentation/org_branch_controller.dart';
import 'attendance_controller.dart';

class DashboardScreen extends StatelessWidget {
  final AttendanceController attendanceController;
  final OrgBranchController orgBranchController;
  final VoidCallback onOpenScanner;

  const DashboardScreen({
    super.key,
    required this.attendanceController,
    required this.orgBranchController,
    required this.onOpenScanner,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return ListenableBuilder(
      listenable: Listenable.merge([attendanceController, orgBranchController]),
      builder: (context, _) {
        final branchId = orgBranchController.activeBranchId;
        final occ = attendanceController.occupancy;
        final live = attendanceController.liveAttendees;
        final pendingCount = attendanceController.pendingQueueCount;

        return RefreshIndicator(
          onRefresh: () => attendanceController.refreshBranchDashboard(branchId),
          child: LayoutBuilder(
            builder: (context, constraints) {
              final isWide = constraints.maxWidth >= AppConfig.tabletBreakpoint;

              return ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  _BranchHeader(
                    orgBranchController: orgBranchController,
                    attendanceController: attendanceController,
                    onOpenScanner: onOpenScanner,
                  ),
                  const SizedBox(height: 16),
                  if (pendingCount > 0 || attendanceController.isOfflineMode) ...[
                    _OfflineSyncCard(
                      pendingCount: pendingCount,
                      isOffline: attendanceController.isOfflineMode,
                      isSyncing: attendanceController.isSyncing,
                      onSync: () async {
                        final summary = await attendanceController.syncOfflineQueue(
                          branchId: branchId,
                        );
                        if (context.mounted) {
                          ScaffoldMessenger.of(context).showSnackBar(
                            SnackBar(
                              content: Text(
                                l10n.syncCompleteMessage(summary.syncedCount),
                              ),
                            ),
                          );
                        }
                      },
                    ),
                    const SizedBox(height: 16),
                  ],
                  if (isWide)
                    Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Expanded(
                          child: _OccupancyCard(
                            occupancy: occ,
                            liveCount: live.length,
                          ),
                        ),
                        const SizedBox(width: 16),
                        Expanded(
                          flex: 2,
                          child: _LiveAttendeesCard(
                            live: live,
                            isLoading: attendanceController.isLoading,
                            onCheckOut: (id) {
                              if (branchId != null) {
                                attendanceController.submitCheckOut(
                                  attendanceId: id,
                                  branchId: branchId,
                                );
                              }
                            },
                          ),
                        ),
                      ],
                    )
                  else ...[
                    _OccupancyCard(
                      occupancy: occ,
                      liveCount: live.length,
                    ),
                    const SizedBox(height: 16),
                    _LiveAttendeesCard(
                      live: live,
                      isLoading: attendanceController.isLoading,
                      onCheckOut: (id) {
                        if (branchId != null) {
                          attendanceController.submitCheckOut(
                            attendanceId: id,
                            branchId: branchId,
                          );
                        }
                      },
                    ),
                  ],
                ],
              );
            },
          ),
        );
      },
    );
  }
}

class _BranchHeader extends StatelessWidget {
  final OrgBranchController orgBranchController;
  final AttendanceController attendanceController;
  final VoidCallback onOpenScanner;

  const _BranchHeader({
    required this.orgBranchController,
    required this.attendanceController,
    required this.onOpenScanner,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;
    final branches = orgBranchController.branches;
    final activeId = orgBranchController.activeBranchId;

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Wrap(
          spacing: 12,
          runSpacing: 12,
          alignment: WrapAlignment.spaceBetween,
          crossAxisAlignment: WrapCrossAlignment.center,
          children: [
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  l10n.dashboardTitle,
                  style: Theme.of(context).textTheme.titleLarge?.copyWith(
                        fontWeight: FontWeight.bold,
                      ),
                ),
                const SizedBox(height: 4),
                Text(
                  attendanceController.isOfflineMode
                      ? l10n.offlineLabel
                      : l10n.onlineLabel,
                  style: TextStyle(
                    color: attendanceController.isOfflineMode
                        ? AppColors.statusWarning
                        : AppColors.statusSuccess,
                    fontWeight: FontWeight.w600,
                    fontSize: 12,
                  ),
                ),
              ],
            ),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              crossAxisAlignment: WrapCrossAlignment.center,
              children: [
                if (branches.isNotEmpty)
                  ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: 240),
                    child: DropdownButton<String>(
                      isExpanded: true,
                      value: activeId,
                      underline: const SizedBox.shrink(),
                      dropdownColor: AppColors.surfaceElevatedDark,
                      items: branches
                          .map(
                            (b) => DropdownMenuItem<String>(
                              value: b.id,
                              child: Text(
                                '${b.name} (${b.code})',
                                overflow: TextOverflow.ellipsis,
                              ),
                            ),
                          )
                          .toList(),
                      onChanged: (value) async {
                        if (value != null) {
                          await orgBranchController.selectBranch(value);
                          await attendanceController.refreshBranchDashboard(value);
                        }
                      },
                    ),
                  ),
                FilledButton.icon(
                  onPressed: onOpenScanner,
                  icon: const Icon(Icons.qr_code_scanner, size: 18),
                  label: Text(l10n.navScanner),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class _OfflineSyncCard extends StatelessWidget {
  final int pendingCount;
  final bool isOffline;
  final bool isSyncing;
  final VoidCallback onSync;

  const _OfflineSyncCard({
    required this.pendingCount,
    required this.isOffline,
    required this.isSyncing,
    required this.onSync,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return Card(
      color: AppColors.statusWarning.withValues(alpha: 0.10),
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Row(
          children: [
            Icon(
              isOffline ? Icons.cloud_off : Icons.sync,
              color: AppColors.statusWarning,
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Text(
                l10n.pendingOfflineQueue(pendingCount),
                style: const TextStyle(fontWeight: FontWeight.w600),
              ),
            ),
            if (pendingCount > 0)
              FilledButton(
                onPressed: isSyncing ? null : onSync,
                child: Text(isSyncing ? l10n.syncInProgress : l10n.syncNowAction),
              ),
          ],
        ),
      ),
    );
  }
}

class _OccupancyCard extends StatelessWidget {
  final dynamic occupancy;
  final int liveCount;

  const _OccupancyCard({
    required this.occupancy,
    required this.liveCount,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;
    final current = occupancy?.currentOccupancy as int? ?? liveCount;
    final capacity = occupancy?.capacity as int? ?? 0;
    final pct = occupancy?.occupancyRatePercentage as double? ?? 0.0;
    final exceeded = occupancy?.isCapacityExceeded as bool? ?? false;

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            SizedBox(
              width: double.infinity,
              child: Wrap(
                spacing: 8,
                runSpacing: 8,
                alignment: WrapAlignment.spaceBetween,
                crossAxisAlignment: WrapCrossAlignment.center,
                children: [
                  Text(
                    l10n.currentOccupancy,
                    style: const TextStyle(
                      color: AppColors.textSecondary,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  StatusBadge(
                    label: exceeded ? l10n.capacityExceeded : l10n.admissionsOpen,
                    color: exceeded
                        ? AppColors.statusDanger
                        : AppColors.statusSuccess,
                  ),
                ],
              ),
            ),
            const SizedBox(height: 12),
            Text(
              capacity > 0 ? '$current / $capacity' : '$current',
              style: Theme.of(context).textTheme.displaySmall?.copyWith(
                    fontWeight: FontWeight.bold,
                    color: exceeded
                        ? AppColors.statusDanger
                        : AppColors.textPrimary,
                  ),
            ),
            if (capacity > 0) ...[
              const SizedBox(height: 10),
              ClipRRect(
                borderRadius: BorderRadius.circular(8),
                child: LinearProgressIndicator(
                  minHeight: 8,
                  value: (pct / 100).clamp(0.0, 1.0),
                  backgroundColor: AppColors.surfaceElevatedDark,
                  color: exceeded
                      ? AppColors.statusDanger
                      : pct >= 75
                          ? AppColors.statusWarning
                          : AppColors.statusSuccess,
                ),
              ),
            ],
            const SizedBox(height: 12),
            Text(
              '${l10n.activeOnPremises}: $liveCount',
              style: const TextStyle(color: AppColors.textSecondary),
            ),
          ],
        ),
      ),
    );
  }
}

class _LiveAttendeesCard extends StatelessWidget {
  final List<dynamic> live;
  final bool isLoading;
  final ValueChanged<String> onCheckOut;

  const _LiveAttendeesCard({
    required this.live,
    required this.isLoading,
    required this.onCheckOut,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;
    final timeFormat = DateFormat.Hm();

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  '${l10n.liveAttendees} (${live.length})',
                  style: Theme.of(context).textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.bold,
                      ),
                ),
                if (isLoading)
                  const SizedBox(
                    width: 18,
                    height: 18,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  ),
              ],
            ),
            const SizedBox(height: 12),
            if (live.isEmpty)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 24),
                child: Center(
                  child: Text(
                    l10n.noLiveAttendees,
                    style: const TextStyle(color: AppColors.textSecondary),
                    textAlign: TextAlign.center,
                  ),
                ),
              )
            else
              ListView.separated(
                shrinkWrap: true,
                physics: const NeverScrollableScrollPhysics(),
                itemCount: live.length,
                separatorBuilder: (_, __) => const Divider(height: 16),
                itemBuilder: (context, index) {
                  final item = live[index];
                  final name = (item.customerName as String?) ??
                      (item.customerNumber as String?) ??
                      l10n.unknownLabel;
                  return ListTile(
                    contentPadding: EdgeInsets.zero,
                    leading: CircleAvatar(
                      backgroundColor: AppColors.surfaceElevatedDark,
                      child: Text(
                        name.isNotEmpty ? name[0].toUpperCase() : 'M',
                        style: const TextStyle(color: AppColors.brandPrimary),
                      ),
                    ),
                    title: Text(name),
                    subtitle: Text(
                      '${item.planName ?? l10n.activeLabel} • ${timeFormat.format(item.checkInTime.toLocal())}',
                      style: const TextStyle(color: AppColors.textSecondary),
                    ),
                    trailing: OutlinedButton(
                      onPressed: () => onCheckOut(item.id as String),
                      child: Text(l10n.checkOutButton),
                    ),
                  );
                },
              ),
          ],
        ),
      ),
    );
  }
}
