// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for English (`en`).
class AppLocalizationsEn extends AppLocalizations {
  AppLocalizationsEn([String locale = 'en']) : super(locale);

  @override
  String get appTitle => 'Matrixova';

  @override
  String get navDashboard => 'Dashboard';

  @override
  String get navScanner => 'Scanner';

  @override
  String get navPassport => 'Passport';

  @override
  String get navBilling => 'Billing';

  @override
  String get navSettings => 'Settings';

  @override
  String get retryAction => 'Retry';

  @override
  String get refreshAction => 'Refresh';

  @override
  String get cancelAction => 'Cancel';

  @override
  String get confirmAction => 'Confirm';

  @override
  String get saveAction => 'Save';

  @override
  String get closeAction => 'Close';

  @override
  String get syncNowAction => 'Sync Now';

  @override
  String get allFilter => 'All';

  @override
  String get searchHint => 'Search members, number, or email...';

  @override
  String get loadingLabel => 'Loading...';

  @override
  String get unknownLabel => 'Unknown';

  @override
  String get activeLabel => 'Active';

  @override
  String get offlineLabel => 'Offline';

  @override
  String get onlineLabel => 'Online';

  @override
  String get pendingSyncLabel => 'Pending Sync';

  @override
  String get syncedLabel => 'Synced';

  @override
  String get loginTitle => 'Matrixova Access';

  @override
  String get loginSubtitle =>
      'Sign in to manage members, check-ins, subscriptions, and billing';

  @override
  String get emailLabel => 'Work Email';

  @override
  String get passwordLabel => 'Password';

  @override
  String get apiEndpointLabel => 'Backend API URL';

  @override
  String get signInButton => 'Sign In';

  @override
  String get signingIn => 'Signing in...';

  @override
  String get biometricUnlock => 'Unlock with Biometrics';

  @override
  String get biometricReason => 'Authenticate to unlock your Matrixova session';

  @override
  String get logoutButton => 'Sign Out';

  @override
  String get selectOrganization => 'Select Organization';

  @override
  String get selectBranch => 'Select Branch';

  @override
  String get activeOrganization => 'Organization';

  @override
  String get activeBranch => 'Active Branch';

  @override
  String get noBranchesAvailable =>
      'No branches configured for this organization';

  @override
  String get sessionExpiredMessage =>
      'Your session expired. Please sign in again.';

  @override
  String get invalidCredentials => 'Invalid email or password';

  @override
  String get dashboardTitle => 'Facility Operations';

  @override
  String get currentOccupancy => 'Current Occupancy';

  @override
  String get capacityStatus => 'Capacity Status';

  @override
  String get admissionsOpen => 'Admissions Open';

  @override
  String get capacityExceeded => 'Capacity Exceeded';

  @override
  String get activeOnPremises => 'Active On-Premises';

  @override
  String get liveAttendees => 'Live On-Premises';

  @override
  String get checkOutButton => 'Check Out';

  @override
  String get noLiveAttendees =>
      'No members currently checked in at this branch';

  @override
  String pendingOfflineQueue(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count offline check-ins pending sync',
      one: '1 offline check-in pending sync',
      zero: 'No offline events pending',
    );
    return '$_temp0';
  }

  @override
  String get syncQueueNow => 'Synchronize Queue';

  @override
  String syncCompleteMessage(int count) {
    return 'Synchronized $count queued attendance events';
  }

  @override
  String get syncInProgress => 'Synchronizing...';

  @override
  String get scannerTitle => 'Operator Check-in';

  @override
  String get scannerSubtitle =>
      'Scan opaque member QR pass or submit token manually';

  @override
  String get cameraScannerTab => 'Camera Scan';

  @override
  String get manualEntryTab => 'Manual Entry';

  @override
  String get qrTokenHint => 'Enter or scan opaque QR token (e.g. QR_...)';

  @override
  String get validateCheckIn => 'Validate Check-in';

  @override
  String get checkOutByQr => 'Check Out by QR';

  @override
  String get manualCustomerCheckIn => 'Manual Member Check-in';

  @override
  String get accessGranted => 'Access Granted';

  @override
  String get accessDenied => 'Access Denied';

  @override
  String get overCapacity => 'Over Capacity';

  @override
  String get queuedOfflineTitle => 'Queued for Offline Sync';

  @override
  String get queuedOfflineSubtitle =>
      'Network unreachable. Event stored securely and will sync when online.';

  @override
  String get denialReason => 'Reason';

  @override
  String get attendanceHistory => 'Attendance History';

  @override
  String get filterByStatus => 'Filter by Status';

  @override
  String get statusApproved => 'Approved';

  @override
  String get statusRejected => 'Rejected';

  @override
  String get statusOverCapacity => 'Over Capacity';

  @override
  String get methodQrCode => 'QR Code';

  @override
  String get methodManualStaff => 'Manual Staff';

  @override
  String get checkedInAt => 'Checked In';

  @override
  String get checkedOutAt => 'Checked Out';

  @override
  String get stillInside => 'Inside';

  @override
  String get noAttendanceRecords => 'No attendance records found';

  @override
  String get retrySync => 'Retry Failed';

  @override
  String get clearSynced => 'Clear Synced';

  @override
  String get passportTitle => 'Member Digital Passport';

  @override
  String get selectMemberPrompt =>
      'Select a member to view their digital pass, subscriptions, and attendance';

  @override
  String get memberNumber => 'Member #';

  @override
  String get statusLabel => 'Status';

  @override
  String get qrPassTitle => 'Opaque QR Pass';

  @override
  String get qrPassValid => 'Pass Active';

  @override
  String get qrPassInvalid => 'Pass Inactive';

  @override
  String get rotateQrButton => 'Rotate QR Pass';

  @override
  String get qrRotatedSuccess => 'QR pass rotated and previous token revoked';

  @override
  String get cachedOfflineBadge => 'Cached Passport';

  @override
  String get noMemberSelected => 'Select a member from the directory';

  @override
  String get emergencyContact => 'Emergency Contact';

  @override
  String get branchLabel => 'Home Branch';

  @override
  String get subscriptionsTitle => 'Subscriptions';

  @override
  String get planLabel => 'Plan';

  @override
  String get billingCycleLabel => 'Billing Cycle';

  @override
  String get validityPeriod => 'Validity Period';

  @override
  String get nextBillingDate => 'Next Billing';

  @override
  String get autoRenewLabel => 'Auto-Renew';

  @override
  String get yesLabel => 'Yes';

  @override
  String get noLabel => 'No';

  @override
  String get freezeQuota => 'Freeze Quota';

  @override
  String get pauseSubscription => 'Pause';

  @override
  String get resumeSubscription => 'Resume';

  @override
  String get cancelSubscription => 'Cancel';

  @override
  String get pauseReasonHint => 'Reason for freezing subscription';

  @override
  String get noSubscriptionsFound => 'No subscriptions found for this member';

  @override
  String get billingTitle => 'Invoices & Payments';

  @override
  String get invoicesTab => 'Invoices';

  @override
  String get paymentsTab => 'Payments';

  @override
  String get invoiceNumber => 'Invoice #';

  @override
  String get issueDate => 'Issued';

  @override
  String get dueDate => 'Due Date';

  @override
  String get subtotal => 'Subtotal';

  @override
  String get taxAmount => 'Tax';

  @override
  String get discountAmount => 'Discount';

  @override
  String get totalAmount => 'Total';

  @override
  String get paidAmount => 'Paid';

  @override
  String get remainingBalance => 'Remaining Balance';

  @override
  String get paymentMethod => 'Method';

  @override
  String get paidAt => 'Paid At';

  @override
  String get noInvoicesFound => 'No invoices found';

  @override
  String get noPaymentsFound => 'No payments recorded';

  @override
  String get financialBreakdown => 'Financial Breakdown';

  @override
  String get settingsTitle => 'Workspace & Preferences';

  @override
  String get languageLabel => 'Language & Direction';

  @override
  String get englishLtr => 'English (LTR)';

  @override
  String get frenchLtr => 'Français (LTR)';

  @override
  String get arabicRtl => 'العربية (RTL)';

  @override
  String get biometricLockLabel => 'Biometric Unlock';

  @override
  String get biometricLockSubtitle =>
      'Require fingerprint or Face ID to resume saved session';

  @override
  String get serverUrlLabel => 'Server Endpoint';

  @override
  String get securityNotice =>
      'JWT access and refresh tokens are encrypted in OS Keychain / Keystore.';
}
