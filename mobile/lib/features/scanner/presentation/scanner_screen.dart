import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:mobile_scanner/mobile_scanner.dart';
import '../../../core/config/app_config.dart';
import '../../../core/theme/app_colors.dart';
import '../../../core/widgets/status_badge.dart';
import '../../../l10n/app_localizations.dart';
import '../../attendance/presentation/attendance_controller.dart';
import '../../member_pass/presentation/passport_controller.dart';
import '../../organization/presentation/org_branch_controller.dart';

class ScannerScreen extends StatefulWidget {
  final AttendanceController attendanceController;
  final OrgBranchController orgBranchController;
  final PassportController passportController;

  const ScannerScreen({
    super.key,
    required this.attendanceController,
    required this.orgBranchController,
    required this.passportController,
  });

  @override
  State<ScannerScreen> createState() => _ScannerScreenState();
}

class _ScannerScreenState extends State<ScannerScreen>
    with SingleTickerProviderStateMixin {
  late final TabController _tabController;
  final _qrInputCtrl = TextEditingController();
  bool _cameraEnabled = false;
  DateTime? _lastCameraDetectionAt;
  String? _lastCameraToken;

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 3, vsync: this);
  }

  @override
  void dispose() {
    _tabController.dispose();
    _qrInputCtrl.dispose();
    super.dispose();
  }

  Future<void> _submitQrCheckIn(String token) async {
    final branchId = widget.orgBranchController.activeBranchId;
    if (branchId == null || token.trim().isEmpty) return;
    await widget.attendanceController.submitQrCheckIn(
      qrToken: token.trim(),
      branchId: branchId,
    );
  }

  Future<void> _submitQrCheckOut(String token) async {
    final branchId = widget.orgBranchController.activeBranchId;
    if (branchId == null || token.trim().isEmpty) return;
    await widget.attendanceController.submitCheckOutByQr(
      qrToken: token.trim(),
      branchId: branchId,
    );
  }

  void _onBarcodeDetected(BarcodeCapture capture) {
    final now = DateTime.now();
    for (final barcode in capture.barcodes) {
      final raw = barcode.rawValue;
      if (raw == null || raw.trim().isEmpty) continue;
      if (_lastCameraToken == raw &&
          _lastCameraDetectionAt != null &&
          now.difference(_lastCameraDetectionAt!).inSeconds < 3) {
        return;
      }
      _lastCameraToken = raw;
      _lastCameraDetectionAt = now;
      _qrInputCtrl.text = raw;
      _submitQrCheckIn(raw);
      break;
    }
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return ListenableBuilder(
      listenable: Listenable.merge([
        widget.attendanceController,
        widget.orgBranchController,
        widget.passportController,
      ]),
      builder: (context, _) {
        final att = widget.attendanceController;
        final branchId = widget.orgBranchController.activeBranchId;

        return Column(
          children: [
            TabBar(
              controller: _tabController,
              tabs: [
                Tab(text: l10n.scannerTitle),
                Tab(text: l10n.attendanceHistory),
                Tab(
                  text:
                      '${l10n.pendingSyncLabel} (${att.queuedEvents.length})',
                ),
              ],
            ),
            Expanded(
              child: TabBarView(
                controller: _tabController,
                children: [
                  _buildScannerTab(context, l10n, att, branchId),
                  _buildHistoryTab(context, l10n, att, branchId),
                  _buildQueueTab(context, l10n, att, branchId),
                ],
              ),
            ),
          ],
        );
      },
    );
  }

  Widget _buildScannerTab(
    BuildContext context,
    AppLocalizations l10n,
    AttendanceController att,
    String? branchId,
  ) {
    return LayoutBuilder(
      builder: (context, constraints) {
        final isWide = constraints.maxWidth >= AppConfig.tabletBreakpoint;

        final terminalCard = Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            l10n.scannerTitle,
                            style: Theme.of(context)
                                .textTheme
                                .titleMedium
                                ?.copyWith(fontWeight: FontWeight.bold),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            l10n.scannerSubtitle,
                            style: const TextStyle(
                              color: AppColors.textSecondary,
                              fontSize: 13,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Switch(
                      value: _cameraEnabled,
                      onChanged: (v) => setState(() => _cameraEnabled = v),
                    ),
                  ],
                ),
                if (_cameraEnabled) ...[
                  const SizedBox(height: 12),
                  ClipRRect(
                    borderRadius: BorderRadius.circular(12),
                    child: SizedBox(
                      height: 220,
                      child: MobileScanner(onDetect: _onBarcodeDetected),
                    ),
                  ),
                ],
                const SizedBox(height: 14),
                TextField(
                  controller: _qrInputCtrl,
                  decoration: InputDecoration(
                    labelText: l10n.qrTokenHint,
                    prefixIcon: const Icon(Icons.qr_code_2),
                  ),
                  onSubmitted: _submitQrCheckIn,
                ),
                const SizedBox(height: 12),
                Wrap(
                  spacing: 10,
                  runSpacing: 10,
                  children: [
                    FilledButton.icon(
                      onPressed: att.isSubmittingScan || branchId == null
                          ? null
                          : () => _submitQrCheckIn(_qrInputCtrl.text),
                      icon: const Icon(Icons.login),
                      label: Text(l10n.validateCheckIn),
                    ),
                    OutlinedButton.icon(
                      onPressed: att.isSubmittingScan || branchId == null
                          ? null
                          : () => _submitQrCheckOut(_qrInputCtrl.text),
                      icon: const Icon(Icons.logout),
                      label: Text(l10n.checkOutByQr),
                    ),
                  ],
                ),
                if (att.errorMessage != null) ...[
                  const SizedBox(height: 12),
                  Text(
                    att.errorMessage!,
                    style: const TextStyle(color: AppColors.statusDanger),
                  ),
                ],
              ],
            ),
          ),
        );

        final outcomeCard = att.lastScanOutcome != null
            ? _ScanOutcomeCard(
                outcome: att.lastScanOutcome!,
                onDismiss: att.dismissLastScan,
              )
            : _ManualCheckInQuickList(
                customers: widget.passportController.customers,
                branchId: branchId,
                onCheckIn: (customerId) {
                  if (branchId != null) {
                    att.submitManualCheckIn(
                      customerId: customerId,
                      branchId: branchId,
                    );
                  }
                },
              );

        return ListView(
          padding: const EdgeInsets.all(16),
          children: [
            if (isWide)
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(child: terminalCard),
                  const SizedBox(width: 16),
                  Expanded(child: outcomeCard),
                ],
              )
            else ...[
              terminalCard,
              const SizedBox(height: 16),
              outcomeCard,
            ],
          ],
        );
      },
    );
  }

  Widget _buildHistoryTab(
    BuildContext context,
    AppLocalizations l10n,
    AttendanceController att,
    String? branchId,
  ) {
    final df = DateFormat.yMd().add_Hm();
    final statuses = ['', 'APPROVED', 'REJECTED', 'OVER_CAPACITY'];

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: statuses.map((s) {
            final label = switch (s) {
              'APPROVED' => l10n.statusApproved,
              'REJECTED' => l10n.statusRejected,
              'OVER_CAPACITY' => l10n.statusOverCapacity,
              _ => l10n.allFilter,
            };
            return ChoiceChip(
              label: Text(label),
              selected: att.statusFilter == s,
              onSelected: (_) => att.loadHistory(branchId, statusFilter: s),
            );
          }).toList(),
        ),
        const SizedBox(height: 12),
        if (att.history.isEmpty)
          Card(
            child: Padding(
              padding: const EdgeInsets.all(24),
              child: Center(child: Text(l10n.noAttendanceRecords)),
            ),
          )
        else
          ...att.history.map(
            (record) => Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: Card(
                child: ListTile(
                  title: Text(
                    record.customerName ??
                        record.customerNumber ??
                        l10n.unknownLabel,
                  ),
                  subtitle: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        '${df.format(record.checkInTime.toLocal())} • ${record.method}',
                      ),
                      if (record.rejectionReason != null)
                        Text(
                          record.rejectionReason!,
                          style: const TextStyle(color: AppColors.statusDanger),
                        ),
                    ],
                  ),
                  trailing: StatusBadge.forStatus(record.status),
                ),
              ),
            ),
          ),
      ],
    );
  }

  Widget _buildQueueTab(
    BuildContext context,
    AppLocalizations l10n,
    AttendanceController att,
    String? branchId,
  ) {
    final events = att.queuedEvents;

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Wrap(
          spacing: 10,
          runSpacing: 10,
          children: [
            FilledButton.icon(
              onPressed: att.isSyncing
                  ? null
                  : () => att.syncOfflineQueue(
                        branchId: branchId,
                        includeFailed: true,
                      ),
              icon: const Icon(Icons.sync),
              label: Text(
                att.isSyncing ? l10n.syncInProgress : l10n.syncQueueNow,
              ),
            ),
            OutlinedButton.icon(
              onPressed: att.clearSyncedQueue,
              icon: const Icon(Icons.cleaning_services_outlined),
              label: Text(l10n.clearSynced),
            ),
          ],
        ),
        const SizedBox(height: 16),
        if (events.isEmpty)
          Card(
            child: Padding(
              padding: const EdgeInsets.all(24),
              child: Center(child: Text(l10n.pendingOfflineQueue(0))),
            ),
          )
        else
          ...events.map(
            (ev) => Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: Card(
                child: ListTile(
                  title: Text('${ev.action.name} (${ev.qrToken ?? ev.customerId ?? ev.attendanceId ?? ''})'),
                  subtitle: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('ID: ${ev.clientEventId}'),
                      if (ev.lastError != null)
                        Text(
                          ev.lastError!,
                          style: const TextStyle(color: AppColors.statusDanger),
                        ),
                    ],
                  ),
                  trailing: StatusBadge.forStatus(ev.status.name),
                ),
              ),
            ),
          ),
      ],
    );
  }
}

class _ScanOutcomeCard extends StatelessWidget {
  final ScanOutcome outcome;
  final VoidCallback onDismiss;

  const _ScanOutcomeCard({
    required this.outcome,
    required this.onDismiss,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    if (outcome.isQueuedOffline) {
      return Card(
        color: AppColors.statusWarning.withValues(alpha: 0.12),
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    l10n.queuedOfflineTitle,
                    style: const TextStyle(
                      color: AppColors.statusWarning,
                      fontWeight: FontWeight.bold,
                      fontSize: 16,
                    ),
                  ),
                  IconButton(
                    onPressed: onDismiss,
                    icon: const Icon(Icons.close),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              Text(l10n.queuedOfflineSubtitle),
              const SizedBox(height: 8),
              Text(
                'Event: ${outcome.queuedEvent!.clientEventId}',
                style: const TextStyle(
                  color: AppColors.textMuted,
                  fontSize: 12,
                ),
              ),
            ],
          ),
        ),
      );
    }

    final record = outcome.record!;
    final isApproved = record.status == 'APPROVED';
    final statusColor = isApproved
        ? AppColors.statusSuccess
        : (record.status == 'OVER_CAPACITY'
            ? AppColors.statusWarning
            : AppColors.statusDanger);
    final headerText = isApproved
        ? l10n.accessGranted
        : (record.status == 'OVER_CAPACITY'
            ? l10n.overCapacity
            : l10n.accessDenied);

    return Card(
      color: statusColor.withValues(alpha: 0.10),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                StatusBadge(label: headerText, color: statusColor),
                IconButton(onPressed: onDismiss, icon: const Icon(Icons.close)),
              ],
            ),
            const SizedBox(height: 12),
            Text(
              record.customerName ?? l10n.unknownLabel,
              style: Theme.of(context)
                  .textTheme
                  .titleLarge
                  ?.copyWith(fontWeight: FontWeight.bold),
            ),
            if (record.customerNumber != null)
              Text(
                record.customerNumber!,
                style: const TextStyle(color: AppColors.textSecondary),
              ),
            if (record.planName != null) ...[
              const SizedBox(height: 8),
              Text('${l10n.planLabel}: ${record.planName}'),
            ],
            if (record.rejectionReason != null) ...[
              const SizedBox(height: 8),
              Text(
                '${l10n.denialReason}: ${record.rejectionReason}',
                style: const TextStyle(color: AppColors.statusDanger),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _ManualCheckInQuickList extends StatelessWidget {
  final List<dynamic> customers;
  final String? branchId;
  final ValueChanged<String> onCheckIn;

  const _ManualCheckInQuickList({
    required this.customers,
    required this.branchId,
    required this.onCheckIn,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              l10n.manualCustomerCheckIn,
              style: Theme.of(context)
                  .textTheme
                  .titleMedium
                  ?.copyWith(fontWeight: FontWeight.bold),
            ),
            const SizedBox(height: 10),
            if (customers.isEmpty)
              Text(
                l10n.selectMemberPrompt,
                style: const TextStyle(color: AppColors.textSecondary),
              )
            else
              ...customers.take(5).map(
                    (c) => ListTile(
                      contentPadding: EdgeInsets.zero,
                      title: Text(c.fullName as String),
                      subtitle: Text(c.customerNumber as String),
                      trailing: OutlinedButton(
                        onPressed:
                            branchId == null ? null : () => onCheckIn(c.id as String),
                        child: Text(l10n.validateCheckIn),
                      ),
                    ),
                  ),
          ],
        ),
      ),
    );
  }
}
