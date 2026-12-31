class InvoiceItemModel {
  final String id;
  final String description;
  final int quantity;
  final double unitPrice;
  final double totalPrice;

  const InvoiceItemModel({
    required this.id,
    required this.description,
    required this.quantity,
    required this.unitPrice,
    required this.totalPrice,
  });

  factory InvoiceItemModel.fromJson(Map<String, dynamic> json) {
    return InvoiceItemModel(
      id: json['id']?.toString() ?? '',
      description: json['description']?.toString() ?? '',
      quantity: (json['quantity'] as num?)?.toInt() ?? 1,
      unitPrice: (json['unitPrice'] as num?)?.toDouble() ?? 0.0,
      totalPrice: (json['totalPrice'] as num?)?.toDouble() ?? 0.0,
    );
  }
}

class InvoiceModel {
  final String id;
  final String organizationId;
  final String customerId;
  final String? subscriptionId;
  final String invoiceNumber;
  final String status;
  final double subtotal;
  final double taxAmount;
  final double discountAmount;
  final double totalAmount;
  final double paidAmount;
  final double remainingBalance;
  final String currency;
  final String? issueDate;
  final String? dueDate;
  final String? paidAt;
  final String? notes;
  final List<InvoiceItemModel> items;

  const InvoiceModel({
    required this.id,
    required this.organizationId,
    required this.customerId,
    this.subscriptionId,
    required this.invoiceNumber,
    required this.status,
    required this.subtotal,
    required this.taxAmount,
    required this.discountAmount,
    required this.totalAmount,
    required this.paidAmount,
    required this.remainingBalance,
    required this.currency,
    this.issueDate,
    this.dueDate,
    this.paidAt,
    this.notes,
    this.items = const [],
  });

  factory InvoiceModel.fromJson(Map<String, dynamic> json) {
    final rawItems = json['items'] as List<dynamic>? ?? const [];
    return InvoiceModel(
      id: json['id']?.toString() ?? '',
      organizationId: json['organizationId']?.toString() ?? '',
      customerId: json['customerId']?.toString() ?? '',
      subscriptionId: json['subscriptionId']?.toString(),
      invoiceNumber: json['invoiceNumber']?.toString() ?? '',
      status: json['status']?.toString() ?? 'ISSUED',
      subtotal: (json['subtotal'] as num?)?.toDouble() ?? 0.0,
      taxAmount: (json['taxAmount'] as num?)?.toDouble() ?? 0.0,
      discountAmount: (json['discountAmount'] as num?)?.toDouble() ?? 0.0,
      totalAmount: (json['totalAmount'] as num?)?.toDouble() ?? 0.0,
      paidAmount: (json['paidAmount'] as num?)?.toDouble() ?? 0.0,
      remainingBalance: (json['remainingBalance'] as num?)?.toDouble() ?? 0.0,
      currency: json['currency']?.toString() ?? 'USD',
      issueDate: json['issueDate']?.toString(),
      dueDate: json['dueDate']?.toString(),
      paidAt: json['paidAt']?.toString(),
      notes: json['notes']?.toString(),
      items: rawItems
          .whereType<Map<String, dynamic>>()
          .map(InvoiceItemModel.fromJson)
          .toList(),
    );
  }
}

class PaymentModel {
  final String id;
  final String organizationId;
  final String invoiceId;
  final String customerId;
  final String paymentNumber;
  final double amount;
  final String currency;
  final String paymentMethod;
  final String status;
  final String? paidAt;
  final String? notes;

  const PaymentModel({
    required this.id,
    required this.organizationId,
    required this.invoiceId,
    required this.customerId,
    required this.paymentNumber,
    required this.amount,
    required this.currency,
    required this.paymentMethod,
    required this.status,
    this.paidAt,
    this.notes,
  });

  factory PaymentModel.fromJson(Map<String, dynamic> json) {
    return PaymentModel(
      id: json['id']?.toString() ?? '',
      organizationId: json['organizationId']?.toString() ?? '',
      invoiceId: json['invoiceId']?.toString() ?? '',
      customerId: json['customerId']?.toString() ?? '',
      paymentNumber: json['paymentNumber']?.toString() ?? '',
      amount: (json['amount'] as num?)?.toDouble() ?? 0.0,
      currency: json['currency']?.toString() ?? 'USD',
      paymentMethod: json['paymentMethod']?.toString() ?? 'CASH',
      status: json['status']?.toString() ?? 'COMPLETED',
      paidAt: json['paidAt']?.toString(),
      notes: json['notes']?.toString(),
    );
  }
}
