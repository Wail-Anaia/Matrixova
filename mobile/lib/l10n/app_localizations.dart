import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:intl/intl.dart' as intl;

import 'app_localizations_ar.dart';
import 'app_localizations_en.dart';
import 'app_localizations_fr.dart';

// ignore_for_file: type=lint

/// Callers can lookup localized strings with an instance of AppLocalizations
/// returned by `AppLocalizations.of(context)`.
///
/// Applications need to include `AppLocalizations.delegate()` in their app's
/// `localizationDelegates` list, and the locales they support in the app's
/// `supportedLocales` list. For example:
///
/// ```dart
/// import 'l10n/app_localizations.dart';
///
/// return MaterialApp(
///   localizationsDelegates: AppLocalizations.localizationsDelegates,
///   supportedLocales: AppLocalizations.supportedLocales,
///   home: MyApplicationHome(),
/// );
/// ```
///
/// ## Update pubspec.yaml
///
/// Please make sure to update your pubspec.yaml to include the following
/// packages:
///
/// ```yaml
/// dependencies:
///   # Internationalization support.
///   flutter_localizations:
///     sdk: flutter
///   intl: any # Use the pinned version from flutter_localizations
///
///   # Rest of dependencies
/// ```
///
/// ## iOS Applications
///
/// iOS applications define key application metadata, including supported
/// locales, in an Info.plist file that is built into the application bundle.
/// To configure the locales supported by your app, you’ll need to edit this
/// file.
///
/// First, open your project’s ios/Runner.xcworkspace Xcode workspace file.
/// Then, in the Project Navigator, open the Info.plist file under the Runner
/// project’s Runner folder.
///
/// Next, select the Information Property List item, select Add Item from the
/// Editor menu, then select Localizations from the pop-up menu.
///
/// Select and expand the newly-created Localizations item then, for each
/// locale your application supports, add a new item and select the locale
/// you wish to add from the pop-up menu in the Value field. This list should
/// be consistent with the languages listed in the AppLocalizations.supportedLocales
/// property.
abstract class AppLocalizations {
  AppLocalizations(String locale)
      : localeName = intl.Intl.canonicalizedLocale(locale.toString());

  final String localeName;

  static AppLocalizations? of(BuildContext context) {
    return Localizations.of<AppLocalizations>(context, AppLocalizations);
  }

  static const LocalizationsDelegate<AppLocalizations> delegate =
      _AppLocalizationsDelegate();

  /// A list of this localizations delegate along with the default localizations
  /// delegates.
  ///
  /// Returns a list of localizations delegates containing this delegate along with
  /// GlobalMaterialLocalizations.delegate, GlobalCupertinoLocalizations.delegate,
  /// and GlobalWidgetsLocalizations.delegate.
  ///
  /// Additional delegates can be added by appending to this list in
  /// MaterialApp. This list does not have to be used at all if a custom list
  /// of delegates is preferred or required.
  static const List<LocalizationsDelegate<dynamic>> localizationsDelegates =
      <LocalizationsDelegate<dynamic>>[
    delegate,
    GlobalMaterialLocalizations.delegate,
    GlobalCupertinoLocalizations.delegate,
    GlobalWidgetsLocalizations.delegate,
  ];

  /// A list of this localizations delegate's supported locales.
  static const List<Locale> supportedLocales = <Locale>[
    Locale('ar'),
    Locale('en'),
    Locale('fr')
  ];

  /// No description provided for @appTitle.
  ///
  /// In en, this message translates to:
  /// **'Matrixova'**
  String get appTitle;

  /// No description provided for @navDashboard.
  ///
  /// In en, this message translates to:
  /// **'Dashboard'**
  String get navDashboard;

  /// No description provided for @navScanner.
  ///
  /// In en, this message translates to:
  /// **'Scanner'**
  String get navScanner;

  /// No description provided for @navPassport.
  ///
  /// In en, this message translates to:
  /// **'Passport'**
  String get navPassport;

  /// No description provided for @navBilling.
  ///
  /// In en, this message translates to:
  /// **'Billing'**
  String get navBilling;

  /// No description provided for @navSettings.
  ///
  /// In en, this message translates to:
  /// **'Settings'**
  String get navSettings;

  /// No description provided for @retryAction.
  ///
  /// In en, this message translates to:
  /// **'Retry'**
  String get retryAction;

  /// No description provided for @refreshAction.
  ///
  /// In en, this message translates to:
  /// **'Refresh'**
  String get refreshAction;

  /// No description provided for @cancelAction.
  ///
  /// In en, this message translates to:
  /// **'Cancel'**
  String get cancelAction;

  /// No description provided for @confirmAction.
  ///
  /// In en, this message translates to:
  /// **'Confirm'**
  String get confirmAction;

  /// No description provided for @saveAction.
  ///
  /// In en, this message translates to:
  /// **'Save'**
  String get saveAction;

  /// No description provided for @closeAction.
  ///
  /// In en, this message translates to:
  /// **'Close'**
  String get closeAction;

  /// No description provided for @syncNowAction.
  ///
  /// In en, this message translates to:
  /// **'Sync Now'**
  String get syncNowAction;

  /// No description provided for @allFilter.
  ///
  /// In en, this message translates to:
  /// **'All'**
  String get allFilter;

  /// No description provided for @searchHint.
  ///
  /// In en, this message translates to:
  /// **'Search members, number, or email...'**
  String get searchHint;

  /// No description provided for @loadingLabel.
  ///
  /// In en, this message translates to:
  /// **'Loading...'**
  String get loadingLabel;

  /// No description provided for @unknownLabel.
  ///
  /// In en, this message translates to:
  /// **'Unknown'**
  String get unknownLabel;

  /// No description provided for @activeLabel.
  ///
  /// In en, this message translates to:
  /// **'Active'**
  String get activeLabel;

  /// No description provided for @offlineLabel.
  ///
  /// In en, this message translates to:
  /// **'Offline'**
  String get offlineLabel;

  /// No description provided for @onlineLabel.
  ///
  /// In en, this message translates to:
  /// **'Online'**
  String get onlineLabel;

  /// No description provided for @pendingSyncLabel.
  ///
  /// In en, this message translates to:
  /// **'Pending Sync'**
  String get pendingSyncLabel;

  /// No description provided for @syncedLabel.
  ///
  /// In en, this message translates to:
  /// **'Synced'**
  String get syncedLabel;

  /// No description provided for @loginTitle.
  ///
  /// In en, this message translates to:
  /// **'Matrixova Access'**
  String get loginTitle;

  /// No description provided for @loginSubtitle.
  ///
  /// In en, this message translates to:
  /// **'Sign in to manage members, check-ins, subscriptions, and billing'**
  String get loginSubtitle;

  /// No description provided for @emailLabel.
  ///
  /// In en, this message translates to:
  /// **'Work Email'**
  String get emailLabel;

  /// No description provided for @passwordLabel.
  ///
  /// In en, this message translates to:
  /// **'Password'**
  String get passwordLabel;

  /// No description provided for @apiEndpointLabel.
  ///
  /// In en, this message translates to:
  /// **'Backend API URL'**
  String get apiEndpointLabel;

  /// No description provided for @signInButton.
  ///
  /// In en, this message translates to:
  /// **'Sign In'**
  String get signInButton;

  /// No description provided for @signingIn.
  ///
  /// In en, this message translates to:
  /// **'Signing in...'**
  String get signingIn;

  /// No description provided for @biometricUnlock.
  ///
  /// In en, this message translates to:
  /// **'Unlock with Biometrics'**
  String get biometricUnlock;

  /// No description provided for @biometricReason.
  ///
  /// In en, this message translates to:
  /// **'Authenticate to unlock your Matrixova session'**
  String get biometricReason;

  /// No description provided for @logoutButton.
  ///
  /// In en, this message translates to:
  /// **'Sign Out'**
  String get logoutButton;

  /// No description provided for @selectOrganization.
  ///
  /// In en, this message translates to:
  /// **'Select Organization'**
  String get selectOrganization;

  /// No description provided for @selectBranch.
  ///
  /// In en, this message translates to:
  /// **'Select Branch'**
  String get selectBranch;

  /// No description provided for @activeOrganization.
  ///
  /// In en, this message translates to:
  /// **'Organization'**
  String get activeOrganization;

  /// No description provided for @activeBranch.
  ///
  /// In en, this message translates to:
  /// **'Active Branch'**
  String get activeBranch;

  /// No description provided for @noBranchesAvailable.
  ///
  /// In en, this message translates to:
  /// **'No branches configured for this organization'**
  String get noBranchesAvailable;

  /// No description provided for @sessionExpiredMessage.
  ///
  /// In en, this message translates to:
  /// **'Your session expired. Please sign in again.'**
  String get sessionExpiredMessage;

  /// No description provided for @invalidCredentials.
  ///
  /// In en, this message translates to:
  /// **'Invalid email or password'**
  String get invalidCredentials;

  /// No description provided for @dashboardTitle.
  ///
  /// In en, this message translates to:
  /// **'Facility Operations'**
  String get dashboardTitle;

  /// No description provided for @currentOccupancy.
  ///
  /// In en, this message translates to:
  /// **'Current Occupancy'**
  String get currentOccupancy;

  /// No description provided for @capacityStatus.
  ///
  /// In en, this message translates to:
  /// **'Capacity Status'**
  String get capacityStatus;

  /// No description provided for @admissionsOpen.
  ///
  /// In en, this message translates to:
  /// **'Admissions Open'**
  String get admissionsOpen;

  /// No description provided for @capacityExceeded.
  ///
  /// In en, this message translates to:
  /// **'Capacity Exceeded'**
  String get capacityExceeded;

  /// No description provided for @activeOnPremises.
  ///
  /// In en, this message translates to:
  /// **'Active On-Premises'**
  String get activeOnPremises;

  /// No description provided for @liveAttendees.
  ///
  /// In en, this message translates to:
  /// **'Live On-Premises'**
  String get liveAttendees;

  /// No description provided for @checkOutButton.
  ///
  /// In en, this message translates to:
  /// **'Check Out'**
  String get checkOutButton;

  /// No description provided for @noLiveAttendees.
  ///
  /// In en, this message translates to:
  /// **'No members currently checked in at this branch'**
  String get noLiveAttendees;

  /// No description provided for @pendingOfflineQueue.
  ///
  /// In en, this message translates to:
  /// **'{count, plural, =0{No offline events pending} =1{1 offline check-in pending sync} other{{count} offline check-ins pending sync}}'**
  String pendingOfflineQueue(int count);

  /// No description provided for @syncQueueNow.
  ///
  /// In en, this message translates to:
  /// **'Synchronize Queue'**
  String get syncQueueNow;

  /// No description provided for @syncCompleteMessage.
  ///
  /// In en, this message translates to:
  /// **'Synchronized {count} queued attendance events'**
  String syncCompleteMessage(int count);

  /// No description provided for @syncInProgress.
  ///
  /// In en, this message translates to:
  /// **'Synchronizing...'**
  String get syncInProgress;

  /// No description provided for @scannerTitle.
  ///
  /// In en, this message translates to:
  /// **'Operator Check-in'**
  String get scannerTitle;

  /// No description provided for @scannerSubtitle.
  ///
  /// In en, this message translates to:
  /// **'Scan opaque member QR pass or submit token manually'**
  String get scannerSubtitle;

  /// No description provided for @cameraScannerTab.
  ///
  /// In en, this message translates to:
  /// **'Camera Scan'**
  String get cameraScannerTab;

  /// No description provided for @manualEntryTab.
  ///
  /// In en, this message translates to:
  /// **'Manual Entry'**
  String get manualEntryTab;

  /// No description provided for @qrTokenHint.
  ///
  /// In en, this message translates to:
  /// **'Enter or scan opaque QR token (e.g. QR_...)'**
  String get qrTokenHint;

  /// No description provided for @validateCheckIn.
  ///
  /// In en, this message translates to:
  /// **'Validate Check-in'**
  String get validateCheckIn;

  /// No description provided for @checkOutByQr.
  ///
  /// In en, this message translates to:
  /// **'Check Out by QR'**
  String get checkOutByQr;

  /// No description provided for @manualCustomerCheckIn.
  ///
  /// In en, this message translates to:
  /// **'Manual Member Check-in'**
  String get manualCustomerCheckIn;

  /// No description provided for @accessGranted.
  ///
  /// In en, this message translates to:
  /// **'Access Granted'**
  String get accessGranted;

  /// No description provided for @accessDenied.
  ///
  /// In en, this message translates to:
  /// **'Access Denied'**
  String get accessDenied;

  /// No description provided for @overCapacity.
  ///
  /// In en, this message translates to:
  /// **'Over Capacity'**
  String get overCapacity;

  /// No description provided for @queuedOfflineTitle.
  ///
  /// In en, this message translates to:
  /// **'Queued for Offline Sync'**
  String get queuedOfflineTitle;

  /// No description provided for @queuedOfflineSubtitle.
  ///
  /// In en, this message translates to:
  /// **'Network unreachable. Event stored securely and will sync when online.'**
  String get queuedOfflineSubtitle;

  /// No description provided for @denialReason.
  ///
  /// In en, this message translates to:
  /// **'Reason'**
  String get denialReason;

  /// No description provided for @attendanceHistory.
  ///
  /// In en, this message translates to:
  /// **'Attendance History'**
  String get attendanceHistory;

  /// No description provided for @filterByStatus.
  ///
  /// In en, this message translates to:
  /// **'Filter by Status'**
  String get filterByStatus;

  /// No description provided for @statusApproved.
  ///
  /// In en, this message translates to:
  /// **'Approved'**
  String get statusApproved;

  /// No description provided for @statusRejected.
  ///
  /// In en, this message translates to:
  /// **'Rejected'**
  String get statusRejected;

  /// No description provided for @statusOverCapacity.
  ///
  /// In en, this message translates to:
  /// **'Over Capacity'**
  String get statusOverCapacity;

  /// No description provided for @methodQrCode.
  ///
  /// In en, this message translates to:
  /// **'QR Code'**
  String get methodQrCode;

  /// No description provided for @methodManualStaff.
  ///
  /// In en, this message translates to:
  /// **'Manual Staff'**
  String get methodManualStaff;

  /// No description provided for @checkedInAt.
  ///
  /// In en, this message translates to:
  /// **'Checked In'**
  String get checkedInAt;

  /// No description provided for @checkedOutAt.
  ///
  /// In en, this message translates to:
  /// **'Checked Out'**
  String get checkedOutAt;

  /// No description provided for @stillInside.
  ///
  /// In en, this message translates to:
  /// **'Inside'**
  String get stillInside;

  /// No description provided for @noAttendanceRecords.
  ///
  /// In en, this message translates to:
  /// **'No attendance records found'**
  String get noAttendanceRecords;

  /// No description provided for @retrySync.
  ///
  /// In en, this message translates to:
  /// **'Retry Failed'**
  String get retrySync;

  /// No description provided for @clearSynced.
  ///
  /// In en, this message translates to:
  /// **'Clear Synced'**
  String get clearSynced;

  /// No description provided for @passportTitle.
  ///
  /// In en, this message translates to:
  /// **'Member Digital Passport'**
  String get passportTitle;

  /// No description provided for @selectMemberPrompt.
  ///
  /// In en, this message translates to:
  /// **'Select a member to view their digital pass, subscriptions, and attendance'**
  String get selectMemberPrompt;

  /// No description provided for @memberNumber.
  ///
  /// In en, this message translates to:
  /// **'Member #'**
  String get memberNumber;

  /// No description provided for @statusLabel.
  ///
  /// In en, this message translates to:
  /// **'Status'**
  String get statusLabel;

  /// No description provided for @qrPassTitle.
  ///
  /// In en, this message translates to:
  /// **'Opaque QR Pass'**
  String get qrPassTitle;

  /// No description provided for @qrPassValid.
  ///
  /// In en, this message translates to:
  /// **'Pass Active'**
  String get qrPassValid;

  /// No description provided for @qrPassInvalid.
  ///
  /// In en, this message translates to:
  /// **'Pass Inactive'**
  String get qrPassInvalid;

  /// No description provided for @rotateQrButton.
  ///
  /// In en, this message translates to:
  /// **'Rotate QR Pass'**
  String get rotateQrButton;

  /// No description provided for @qrRotatedSuccess.
  ///
  /// In en, this message translates to:
  /// **'QR pass rotated and previous token revoked'**
  String get qrRotatedSuccess;

  /// No description provided for @cachedOfflineBadge.
  ///
  /// In en, this message translates to:
  /// **'Cached Passport'**
  String get cachedOfflineBadge;

  /// No description provided for @noMemberSelected.
  ///
  /// In en, this message translates to:
  /// **'Select a member from the directory'**
  String get noMemberSelected;

  /// No description provided for @emergencyContact.
  ///
  /// In en, this message translates to:
  /// **'Emergency Contact'**
  String get emergencyContact;

  /// No description provided for @branchLabel.
  ///
  /// In en, this message translates to:
  /// **'Home Branch'**
  String get branchLabel;

  /// No description provided for @subscriptionsTitle.
  ///
  /// In en, this message translates to:
  /// **'Subscriptions'**
  String get subscriptionsTitle;

  /// No description provided for @planLabel.
  ///
  /// In en, this message translates to:
  /// **'Plan'**
  String get planLabel;

  /// No description provided for @billingCycleLabel.
  ///
  /// In en, this message translates to:
  /// **'Billing Cycle'**
  String get billingCycleLabel;

  /// No description provided for @validityPeriod.
  ///
  /// In en, this message translates to:
  /// **'Validity Period'**
  String get validityPeriod;

  /// No description provided for @nextBillingDate.
  ///
  /// In en, this message translates to:
  /// **'Next Billing'**
  String get nextBillingDate;

  /// No description provided for @autoRenewLabel.
  ///
  /// In en, this message translates to:
  /// **'Auto-Renew'**
  String get autoRenewLabel;

  /// No description provided for @yesLabel.
  ///
  /// In en, this message translates to:
  /// **'Yes'**
  String get yesLabel;

  /// No description provided for @noLabel.
  ///
  /// In en, this message translates to:
  /// **'No'**
  String get noLabel;

  /// No description provided for @freezeQuota.
  ///
  /// In en, this message translates to:
  /// **'Freeze Quota'**
  String get freezeQuota;

  /// No description provided for @pauseSubscription.
  ///
  /// In en, this message translates to:
  /// **'Pause'**
  String get pauseSubscription;

  /// No description provided for @resumeSubscription.
  ///
  /// In en, this message translates to:
  /// **'Resume'**
  String get resumeSubscription;

  /// No description provided for @cancelSubscription.
  ///
  /// In en, this message translates to:
  /// **'Cancel'**
  String get cancelSubscription;

  /// No description provided for @pauseReasonHint.
  ///
  /// In en, this message translates to:
  /// **'Reason for freezing subscription'**
  String get pauseReasonHint;

  /// No description provided for @noSubscriptionsFound.
  ///
  /// In en, this message translates to:
  /// **'No subscriptions found for this member'**
  String get noSubscriptionsFound;

  /// No description provided for @billingTitle.
  ///
  /// In en, this message translates to:
  /// **'Invoices & Payments'**
  String get billingTitle;

  /// No description provided for @invoicesTab.
  ///
  /// In en, this message translates to:
  /// **'Invoices'**
  String get invoicesTab;

  /// No description provided for @paymentsTab.
  ///
  /// In en, this message translates to:
  /// **'Payments'**
  String get paymentsTab;

  /// No description provided for @invoiceNumber.
  ///
  /// In en, this message translates to:
  /// **'Invoice #'**
  String get invoiceNumber;

  /// No description provided for @issueDate.
  ///
  /// In en, this message translates to:
  /// **'Issued'**
  String get issueDate;

  /// No description provided for @dueDate.
  ///
  /// In en, this message translates to:
  /// **'Due Date'**
  String get dueDate;

  /// No description provided for @subtotal.
  ///
  /// In en, this message translates to:
  /// **'Subtotal'**
  String get subtotal;

  /// No description provided for @taxAmount.
  ///
  /// In en, this message translates to:
  /// **'Tax'**
  String get taxAmount;

  /// No description provided for @discountAmount.
  ///
  /// In en, this message translates to:
  /// **'Discount'**
  String get discountAmount;

  /// No description provided for @totalAmount.
  ///
  /// In en, this message translates to:
  /// **'Total'**
  String get totalAmount;

  /// No description provided for @paidAmount.
  ///
  /// In en, this message translates to:
  /// **'Paid'**
  String get paidAmount;

  /// No description provided for @remainingBalance.
  ///
  /// In en, this message translates to:
  /// **'Remaining Balance'**
  String get remainingBalance;

  /// No description provided for @paymentMethod.
  ///
  /// In en, this message translates to:
  /// **'Method'**
  String get paymentMethod;

  /// No description provided for @paidAt.
  ///
  /// In en, this message translates to:
  /// **'Paid At'**
  String get paidAt;

  /// No description provided for @noInvoicesFound.
  ///
  /// In en, this message translates to:
  /// **'No invoices found'**
  String get noInvoicesFound;

  /// No description provided for @noPaymentsFound.
  ///
  /// In en, this message translates to:
  /// **'No payments recorded'**
  String get noPaymentsFound;

  /// No description provided for @financialBreakdown.
  ///
  /// In en, this message translates to:
  /// **'Financial Breakdown'**
  String get financialBreakdown;

  /// No description provided for @settingsTitle.
  ///
  /// In en, this message translates to:
  /// **'Workspace & Preferences'**
  String get settingsTitle;

  /// No description provided for @languageLabel.
  ///
  /// In en, this message translates to:
  /// **'Language & Direction'**
  String get languageLabel;

  /// No description provided for @englishLtr.
  ///
  /// In en, this message translates to:
  /// **'English (LTR)'**
  String get englishLtr;

  /// No description provided for @frenchLtr.
  ///
  /// In en, this message translates to:
  /// **'Français (LTR)'**
  String get frenchLtr;

  /// No description provided for @arabicRtl.
  ///
  /// In en, this message translates to:
  /// **'العربية (RTL)'**
  String get arabicRtl;

  /// No description provided for @biometricLockLabel.
  ///
  /// In en, this message translates to:
  /// **'Biometric Unlock'**
  String get biometricLockLabel;

  /// No description provided for @biometricLockSubtitle.
  ///
  /// In en, this message translates to:
  /// **'Require fingerprint or Face ID to resume saved session'**
  String get biometricLockSubtitle;

  /// No description provided for @serverUrlLabel.
  ///
  /// In en, this message translates to:
  /// **'Server Endpoint'**
  String get serverUrlLabel;

  /// No description provided for @securityNotice.
  ///
  /// In en, this message translates to:
  /// **'JWT access and refresh tokens are encrypted in OS Keychain / Keystore.'**
  String get securityNotice;
}

class _AppLocalizationsDelegate
    extends LocalizationsDelegate<AppLocalizations> {
  const _AppLocalizationsDelegate();

  @override
  Future<AppLocalizations> load(Locale locale) {
    return SynchronousFuture<AppLocalizations>(lookupAppLocalizations(locale));
  }

  @override
  bool isSupported(Locale locale) =>
      <String>['ar', 'en', 'fr'].contains(locale.languageCode);

  @override
  bool shouldReload(_AppLocalizationsDelegate old) => false;
}

AppLocalizations lookupAppLocalizations(Locale locale) {
  // Lookup logic when only language code is specified.
  switch (locale.languageCode) {
    case 'ar':
      return AppLocalizationsAr();
    case 'en':
      return AppLocalizationsEn();
    case 'fr':
      return AppLocalizationsFr();
  }

  throw FlutterError(
      'AppLocalizations.delegate failed to load unsupported locale "$locale". This is likely '
      'an issue with the localizations generation tool. Please file an issue '
      'on GitHub with a reproducible sample app and the gen-l10n configuration '
      'that was used.');
}
