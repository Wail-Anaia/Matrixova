import 'package:flutter/material.dart';
import '../../../core/theme/app_colors.dart';
import '../../../core/widgets/status_badge.dart';
import '../../../l10n/app_localizations.dart';
import '../domain/subscription_models.dart';

typedef PauseSubscriptionCallback = Future<bool> Function(
  String subscriptionId,
  String startDate,
  String endDate,
  String reason,
);

class SubscriptionsTab extends StatelessWidget {
  final List<SubscriptionSummary> subscriptions;
  final bool isMutating;
  final ValueChanged<String> onResume;
  final PauseSubscriptionCallback onPause;

  const SubscriptionsTab({
    super.key,
    required this.subscriptions,
    required this.isMutating,
    required this.onResume,
    required this.onPause,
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
              l10n.subscriptionsTitle,
              style: Theme.of(context)
                  .textTheme
                  .titleMedium
                  ?.copyWith(fontWeight: FontWeight.bold),
            ),
            const SizedBox(height: 12),
            if (subscriptions.isEmpty)
              Text(
                l10n.noSubscriptionsFound,
                style: const TextStyle(color: AppColors.textSecondary),
              )
            else
              ...subscriptions.map((sub) {
                return Padding(
                  padding: const EdgeInsets.only(bottom: 12),
                  child: Container(
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      color: AppColors.surfaceElevatedDark,
                      borderRadius: BorderRadius.circular(12),
                      border: Border.all(color: AppColors.borderSubtle),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: [
                            Expanded(
                              child: Text(
                                '${sub.planName} (${sub.subscriptionNumber})',
                                style: const TextStyle(
                                  fontWeight: FontWeight.bold,
                                  fontSize: 15,
                                ),
                              ),
                            ),
                            StatusBadge.forStatus(sub.status),
                          ],
                        ),
                        const SizedBox(height: 8),
                        Wrap(
                          spacing: 16,
                          runSpacing: 6,
                          children: [
                            Text(
                              '${l10n.billingCycleLabel}: ${sub.billingCycle} (${sub.price.toStringAsFixed(2)} ${sub.currency})',
                              style: const TextStyle(
                                color: AppColors.textSecondary,
                              ),
                            ),
                            if (sub.startDate != null && sub.endDate != null)
                              Text(
                                '${l10n.validityPeriod}: ${sub.startDate} → ${sub.endDate}',
                                style: const TextStyle(
                                  color: AppColors.textSecondary,
                                ),
                              ),
                            if (sub.nextBillingDate != null)
                              Text(
                                '${l10n.nextBillingDate}: ${sub.nextBillingDate}',
                                style: const TextStyle(
                                  color: AppColors.textSecondary,
                                ),
                              ),
                            Text(
                              '${l10n.autoRenewLabel}: ${sub.autoRenew ? l10n.yesLabel : l10n.noLabel}',
                              style: const TextStyle(
                                color: AppColors.textSecondary,
                              ),
                            ),
                            Text(
                              '${l10n.freezeQuota}: ${sub.freezeCountUsed} (${sub.freezeDaysUsed}d)',
                              style: const TextStyle(
                                color: AppColors.textSecondary,
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 10),
                        Wrap(
                          spacing: 8,
                          children: [
                            if (sub.status == 'ACTIVE' ||
                                sub.status == 'EXPIRING')
                              OutlinedButton(
                                onPressed: isMutating
                                    ? null
                                    : () => _openPauseDialog(context, l10n, sub.id),
                                child: Text(l10n.pauseSubscription),
                              ),
                            if (sub.status == 'PAUSED')
                              FilledButton(
                                onPressed: isMutating
                                    ? null
                                    : () => onResume(sub.id),
                                child: Text(l10n.resumeSubscription),
                              ),
                          ],
                        ),
                      ],
                    ),
                  ),
                );
              }),
          ],
        ),
      ),
    );
  }

  Future<void> _openPauseDialog(
    BuildContext context,
    AppLocalizations l10n,
    String subscriptionId,
  ) async {
    final reasonCtrl = TextEditingController();
    final today = DateTime.now();
    final end = today.add(const Duration(days: 7));
    String fmt(DateTime d) =>
        '${d.year.toString().padLeft(4, '0')}-${d.month.toString().padLeft(2, '0')}-${d.day.toString().padLeft(2, '0')}';

    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogCtx) => AlertDialog(
        title: Text(l10n.pauseSubscription),
        content: TextField(
          controller: reasonCtrl,
          decoration: InputDecoration(labelText: l10n.pauseReasonHint),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(dialogCtx).pop(false),
            child: Text(l10n.cancelAction),
          ),
          FilledButton(
            onPressed: () => Navigator.of(dialogCtx).pop(true),
            child: Text(l10n.confirmAction),
          ),
        ],
      ),
    );

    if (confirmed == true) {
      await onPause(
        subscriptionId,
        fmt(today),
        fmt(end),
        reasonCtrl.text.trim().isEmpty
            ? 'Paused via mobile'
            : reasonCtrl.text.trim(),
      );
    }
    reasonCtrl.dispose();
  }
}
