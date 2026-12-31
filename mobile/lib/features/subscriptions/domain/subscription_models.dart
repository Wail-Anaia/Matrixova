class SubscriptionSummary {
  final String id;
  final String organizationId;
  final String customerId;
  final String customerName;
  final String customerNumber;
  final String planId;
  final String planName;
  final String subscriptionNumber;
  final String status;
  final String? startDate;
  final String? endDate;
  final String? nextBillingDate;
  final bool autoRenew;
  final double price;
  final String currency;
  final String billingCycle;
  final int freezeCountUsed;
  final int freezeDaysUsed;

  const SubscriptionSummary({
    required this.id,
    required this.organizationId,
    required this.customerId,
    required this.customerName,
    required this.customerNumber,
    required this.planId,
    required this.planName,
    required this.subscriptionNumber,
    required this.status,
    this.startDate,
    this.endDate,
    this.nextBillingDate,
    this.autoRenew = false,
    required this.price,
    required this.currency,
    required this.billingCycle,
    this.freezeCountUsed = 0,
    this.freezeDaysUsed = 0,
  });

  factory SubscriptionSummary.fromJson(Map<String, dynamic> json) {
    return SubscriptionSummary(
      id: json['id']?.toString() ?? '',
      organizationId: json['organizationId']?.toString() ?? '',
      customerId: json['customerId']?.toString() ?? '',
      customerName: json['customerName']?.toString() ?? '',
      customerNumber: json['customerNumber']?.toString() ?? '',
      planId: json['planId']?.toString() ?? '',
      planName: json['planName']?.toString() ?? '',
      subscriptionNumber: json['subscriptionNumber']?.toString() ?? '',
      status: json['status']?.toString() ?? 'PENDING',
      startDate: json['startDate']?.toString(),
      endDate: json['endDate']?.toString(),
      nextBillingDate: json['nextBillingDate']?.toString(),
      autoRenew: json['autoRenew'] as bool? ?? false,
      price: (json['price'] as num?)?.toDouble() ?? 0.0,
      currency: json['currency']?.toString() ?? 'USD',
      billingCycle: json['billingCycle']?.toString() ?? 'MONTHLY',
      freezeCountUsed: (json['freezeCountUsed'] as num?)?.toInt() ?? 0,
      freezeDaysUsed: (json['freezeDaysUsed'] as num?)?.toInt() ?? 0,
    );
  }
}

class SubscriptionDetail extends SubscriptionSummary {
  final int maxFreezesAllowed;
  final int maxFreezeDaysTotal;
  final int gracePeriodDays;
  final String? cancellationReason;

  const SubscriptionDetail({
    required super.id,
    required super.organizationId,
    required super.customerId,
    required super.customerName,
    required super.customerNumber,
    required super.planId,
    required super.planName,
    required super.subscriptionNumber,
    required super.status,
    super.startDate,
    super.endDate,
    super.nextBillingDate,
    super.autoRenew,
    required super.price,
    required super.currency,
    required super.billingCycle,
    super.freezeCountUsed,
    super.freezeDaysUsed,
    this.maxFreezesAllowed = 0,
    this.maxFreezeDaysTotal = 0,
    this.gracePeriodDays = 0,
    this.cancellationReason,
  });

  factory SubscriptionDetail.fromJson(Map<String, dynamic> json) {
    return SubscriptionDetail(
      id: json['id']?.toString() ?? '',
      organizationId: json['organizationId']?.toString() ?? '',
      customerId: json['customerId']?.toString() ?? '',
      customerName: json['customerName']?.toString() ?? '',
      customerNumber: json['customerNumber']?.toString() ?? '',
      planId: json['planId']?.toString() ?? '',
      planName: json['planName']?.toString() ?? '',
      subscriptionNumber: json['subscriptionNumber']?.toString() ?? '',
      status: json['status']?.toString() ?? 'PENDING',
      startDate: json['startDate']?.toString(),
      endDate: json['endDate']?.toString(),
      nextBillingDate: json['nextBillingDate']?.toString(),
      autoRenew: json['autoRenew'] as bool? ?? false,
      price: (json['price'] as num?)?.toDouble() ?? 0.0,
      currency: json['currency']?.toString() ?? 'USD',
      billingCycle: json['billingCycle']?.toString() ?? 'MONTHLY',
      freezeCountUsed: (json['freezeCountUsed'] as num?)?.toInt() ?? 0,
      freezeDaysUsed: (json['freezeDaysUsed'] as num?)?.toInt() ?? 0,
      maxFreezesAllowed: (json['maxFreezesAllowed'] as num?)?.toInt() ?? 0,
      maxFreezeDaysTotal: (json['maxFreezeDaysTotal'] as num?)?.toInt() ?? 0,
      gracePeriodDays: (json['gracePeriodDays'] as num?)?.toInt() ?? 0,
      cancellationReason: json['cancellationReason']?.toString(),
    );
  }
}
