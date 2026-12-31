import 'package:flutter/material.dart';
import '../../../core/config/app_config.dart';
import '../../../core/theme/app_colors.dart';
import '../../../core/widgets/status_badge.dart';
import '../../../l10n/app_localizations.dart';
import '../domain/billing_models.dart';
import 'billing_controller.dart';

class BillingScreen extends StatefulWidget {
  final BillingController controller;

  const BillingScreen({super.key, required this.controller});

  @override
  State<BillingScreen> createState() => _BillingScreenState();
}

class _BillingScreenState extends State<BillingScreen>
    with SingleTickerProviderStateMixin {
  late final TabController _tabController;

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 2, vsync: this);
  }

  @override
  void dispose() {
    _tabController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final ctrl = widget.controller;

        return Column(
          children: [
            TabBar(
              controller: _tabController,
              tabs: [
                Tab(text: '${l10n.invoicesTab} (${ctrl.invoices.length})'),
                Tab(text: '${l10n.paymentsTab} (${ctrl.payments.length})'),
              ],
            ),
            if (ctrl.isLoading) const LinearProgressIndicator(),
            Expanded(
              child: TabBarView(
                controller: _tabController,
                children: [
                  _buildInvoicesView(context, l10n, ctrl),
                  _buildPaymentsView(context, l10n, ctrl),
                ],
              ),
            ),
          ],
        );
      },
    );
  }

  Widget _buildInvoicesView(
    BuildContext context,
    AppLocalizations l10n,
    BillingController ctrl,
  ) {
    final statuses = ['', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'VOID'];

    return LayoutBuilder(
      builder: (context, constraints) {
        final isWide = constraints.maxWidth >= AppConfig.tabletBreakpoint;

        final listPane = RefreshIndicator(
          onRefresh: () => ctrl.loadBillingData(),
          child: ListView(
            padding: const EdgeInsets.all(16),
            children: [
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: statuses
                    .map(
                      (s) => ChoiceChip(
                        label: Text(s.isEmpty ? l10n.allFilter : s),
                        selected: ctrl.statusFilter == s,
                        onSelected: (_) => ctrl.loadBillingData(statusFilter: s),
                      ),
                    )
                    .toList(),
              ),
              const SizedBox(height: 12),
              if (ctrl.invoices.isEmpty)
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(24),
                    child: Center(child: Text(l10n.noInvoicesFound)),
                  ),
                )
              else
                ...ctrl.invoices.map(
                  (inv) => Padding(
                    padding: const EdgeInsets.only(bottom: 10),
                    child: Card(
                      child: ListTile(
                        title: Text(inv.invoiceNumber),
                        subtitle: Text(
                          '${l10n.dueDate}: ${inv.dueDate ?? '-'} • ${inv.totalAmount.toStringAsFixed(2)} ${inv.currency}',
                        ),
                        trailing: StatusBadge.forStatus(inv.status),
                        onTap: () async {
                          await ctrl.selectInvoice(inv.id);
                          if (!isWide && context.mounted && ctrl.selectedInvoice != null) {
                            await showModalBottomSheet<void>(
                              context: context,
                              isScrollControlled: true,
                              backgroundColor: AppColors.surfaceDark,
                              builder: (_) => Padding(
                                padding: const EdgeInsets.all(20),
                                child: _InvoiceDetailPanel(
                                  invoice: ctrl.selectedInvoice!,
                                  payments: ctrl.selectedInvoicePayments,
                                ),
                              ),
                            );
                          }
                        },
                      ),
                    ),
                  ),
                ),
            ],
          ),
        );

        if (!isWide) return listPane;

        return Row(
          children: [
            Expanded(flex: 3, child: listPane),
            const VerticalDivider(width: 1),
            Expanded(
              flex: 2,
              child: SingleChildScrollView(
                padding: const EdgeInsets.all(16),
                child: ctrl.selectedInvoice == null
                    ? Card(
                        child: Padding(
                          padding: const EdgeInsets.all(24),
                          child: Center(child: Text(l10n.financialBreakdown)),
                        ),
                      )
                    : _InvoiceDetailPanel(
                        invoice: ctrl.selectedInvoice!,
                        payments: ctrl.selectedInvoicePayments,
                      ),
              ),
            ),
          ],
        );
      },
    );
  }

  Widget _buildPaymentsView(
    BuildContext context,
    AppLocalizations l10n,
    BillingController ctrl,
  ) {
    return RefreshIndicator(
      onRefresh: () => ctrl.loadBillingData(),
      child: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          if (ctrl.payments.isEmpty)
            Card(
              child: Padding(
                padding: const EdgeInsets.all(24),
                child: Center(child: Text(l10n.noPaymentsFound)),
              ),
            )
          else
            ...ctrl.payments.map(
              (pay) => Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: Card(
                  child: ListTile(
                    title: Text(pay.paymentNumber),
                    subtitle: Text(
                      '${pay.paymentMethod} • ${pay.amount.toStringAsFixed(2)} ${pay.currency}',
                    ),
                    trailing: StatusBadge.forStatus(pay.status),
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _InvoiceDetailPanel extends StatelessWidget {
  final InvoiceModel invoice;
  final List<PaymentModel> payments;

  const _InvoiceDetailPanel({
    required this.invoice,
    required this.payments,
  });

  @override
  Widget build(BuildContext context) {
    final l10n = AppLocalizations.of(context)!;

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          mainAxisSize: MainAxisSize.min,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  invoice.invoiceNumber,
                  style: Theme.of(context)
                      .textTheme
                      .titleLarge
                      ?.copyWith(fontWeight: FontWeight.bold),
                ),
                StatusBadge.forStatus(invoice.status),
              ],
            ),
            const SizedBox(height: 12),
            ...invoice.items.map(
              (item) => Padding(
                padding: const EdgeInsets.symmetric(vertical: 4),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Expanded(
                      child: Text('${item.description} x${item.quantity}'),
                    ),
                    Text(
                      '${item.totalPrice.toStringAsFixed(2)} ${invoice.currency}',
                    ),
                  ],
                ),
              ),
            ),
            const Divider(height: 24),
            _AmountRow(
              label: l10n.subtotal,
              value: '${invoice.subtotal.toStringAsFixed(2)} ${invoice.currency}',
            ),
            _AmountRow(
              label: l10n.taxAmount,
              value: '${invoice.taxAmount.toStringAsFixed(2)} ${invoice.currency}',
            ),
            _AmountRow(
              label: l10n.discountAmount,
              value:
                  '-${invoice.discountAmount.toStringAsFixed(2)} ${invoice.currency}',
            ),
            _AmountRow(
              label: l10n.totalAmount,
              value:
                  '${invoice.totalAmount.toStringAsFixed(2)} ${invoice.currency}',
              isBold: true,
            ),
            _AmountRow(
              label: l10n.paidAmount,
              value:
                  '${invoice.paidAmount.toStringAsFixed(2)} ${invoice.currency}',
            ),
            _AmountRow(
              label: l10n.remainingBalance,
              value:
                  '${invoice.remainingBalance.toStringAsFixed(2)} ${invoice.currency}',
              isBold: true,
            ),
            if (payments.isNotEmpty) ...[
              const Divider(height: 24),
              Text(
                l10n.paymentsTab,
                style: const TextStyle(fontWeight: FontWeight.bold),
              ),
              const SizedBox(height: 8),
              ...payments.map(
                (p) => ListTile(
                  dense: true,
                  contentPadding: EdgeInsets.zero,
                  title: Text(p.paymentNumber),
                  subtitle: Text(p.paymentMethod),
                  trailing: Text('${p.amount.toStringAsFixed(2)} ${p.currency}'),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _AmountRow extends StatelessWidget {
  final String label;
  final String value;
  final bool isBold;

  const _AmountRow({
    required this.label,
    required this.value,
    this.isBold = false,
  });

  @override
  Widget build(BuildContext context) {
    final style = TextStyle(
      fontWeight: isBold ? FontWeight.bold : FontWeight.normal,
      color: isBold ? AppColors.textPrimary : AppColors.textSecondary,
    );
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 3),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(label, style: style),
          Text(value, style: style),
        ],
      ),
    );
  }
}
