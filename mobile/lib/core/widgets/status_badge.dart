import 'package:flutter/material.dart';
import '../theme/app_colors.dart';

class StatusBadge extends StatelessWidget {
  final String label;
  final Color color;

  const StatusBadge({
    super.key,
    required this.label,
    required this.color,
  });

  factory StatusBadge.forStatus(String status) {
    final normalized = status.toUpperCase();
    final Color color;
    switch (normalized) {
      case 'ACTIVE':
      case 'APPROVED':
      case 'PAID':
      case 'COMPLETED':
      case 'SYNCED':
        color = AppColors.statusSuccess;
        break;
      case 'PAUSED':
      case 'EXPIRING':
      case 'PARTIALLY_PAID':
      case 'PENDING':
      case 'PENDING_SYNC':
      case 'IN_GRACE_PERIOD':
        color = AppColors.statusWarning;
        break;
      case 'REJECTED':
      case 'OVER_CAPACITY':
      case 'SUSPENDED':
      case 'EXPIRED':
      case 'CANCELLED':
      case 'VOID':
      case 'OVERDUE':
      case 'FAILED':
        color = AppColors.statusDanger;
        break;
      default:
        color = AppColors.statusInfo;
    }
    return StatusBadge(label: status, color: color);
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.14),
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: color.withValues(alpha: 0.4)),
      ),
      child: Text(
        label,
        style: TextStyle(
          color: color,
          fontSize: 11,
          fontWeight: FontWeight.w700,
          letterSpacing: 0.3,
        ),
      ),
    );
  }
}
