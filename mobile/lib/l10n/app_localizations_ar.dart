// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for Arabic (`ar`).
class AppLocalizationsAr extends AppLocalizations {
  AppLocalizationsAr([String locale = 'ar']) : super(locale);

  @override
  String get appTitle => 'ماتريكسوفا';

  @override
  String get navDashboard => 'الرئيسية';

  @override
  String get navScanner => 'الماسح';

  @override
  String get navPassport => 'البطاقة';

  @override
  String get navBilling => 'الفوترة';

  @override
  String get navSettings => 'الإعدادات';

  @override
  String get retryAction => 'إعادة المحاولة';

  @override
  String get refreshAction => 'تحديث';

  @override
  String get cancelAction => 'إلغاء';

  @override
  String get confirmAction => 'تأكيد';

  @override
  String get saveAction => 'حفظ';

  @override
  String get closeAction => 'إغلاق';

  @override
  String get syncNowAction => 'مزامنة الآن';

  @override
  String get allFilter => 'الكل';

  @override
  String get searchHint => 'ابحث بالاسم أو الرقم أو البريد...';

  @override
  String get loadingLabel => 'جارٍ التحميل...';

  @override
  String get unknownLabel => 'غير معروف';

  @override
  String get activeLabel => 'نشط';

  @override
  String get offlineLabel => 'غير متصل';

  @override
  String get onlineLabel => 'متصل';

  @override
  String get pendingSyncLabel => 'بانتظار المزامنة';

  @override
  String get syncedLabel => 'تمت المزامنة';

  @override
  String get loginTitle => 'تسجيل الدخول';

  @override
  String get loginSubtitle =>
      'سجل الدخول لإدارة الأعضاء والحضور والاشتراكات والفواتير';

  @override
  String get emailLabel => 'البريد الإلكتروني';

  @override
  String get passwordLabel => 'كلمة المرور';

  @override
  String get apiEndpointLabel => 'رابط الخادم';

  @override
  String get signInButton => 'دخول';

  @override
  String get signingIn => 'جارٍ التحقق...';

  @override
  String get biometricUnlock => 'الدخول بالبصمة';

  @override
  String get biometricReason => 'تحقق من هويتك لفتح جلسة ماتريكسوفا';

  @override
  String get logoutButton => 'تسجيل الخروج';

  @override
  String get selectOrganization => 'اختر المؤسسة';

  @override
  String get selectBranch => 'اختر الفرع';

  @override
  String get activeOrganization => 'المؤسسة';

  @override
  String get activeBranch => 'الفرع النشط';

  @override
  String get noBranchesAvailable => 'لا توجد فروع مفعلة لهذه المؤسسة';

  @override
  String get sessionExpiredMessage =>
      'انتهت صلاحية الجلسة. يرجى تسجيل الدخول مجدداً.';

  @override
  String get invalidCredentials => 'البريد الإلكتروني أو كلمة المرور غير صحيحة';

  @override
  String get dashboardTitle => 'عمليات المنشأة';

  @override
  String get currentOccupancy => 'الإشغال الحالي';

  @override
  String get capacityStatus => 'حالة السعة';

  @override
  String get admissionsOpen => 'الدخول متاح';

  @override
  String get capacityExceeded => 'السعة مكتملة';

  @override
  String get activeOnPremises => 'المتواجدون حالياً';

  @override
  String get liveAttendees => 'الحضور المباشر';

  @override
  String get checkOutButton => 'تسجيل خروج';

  @override
  String get noLiveAttendees => 'لا يوجد أعضاء متواجدون في هذا الفرع حالياً';

  @override
  String pendingOfflineQueue(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count عمليات حضور بانتظار المزامنة',
      one: 'عملية حضور واحدة بانتظار المزامنة',
      zero: 'لا توجد عمليات حضور معلقة',
    );
    return '$_temp0';
  }

  @override
  String get syncQueueNow => 'مزامنة السجل المعلق';

  @override
  String syncCompleteMessage(int count) {
    return 'تمت مزامنة $count عمليات حضور بنجاح';
  }

  @override
  String get syncInProgress => 'جارٍ المزامنة...';

  @override
  String get scannerTitle => 'تسجيل دخول الأعضاء';

  @override
  String get scannerSubtitle => 'امسح رمز QR الخاص بالعضو أو أدخل الرمز يدوياً';

  @override
  String get cameraScannerTab => 'مسح الكاميرا';

  @override
  String get manualEntryTab => 'إدخال يدوي';

  @override
  String get qrTokenHint => 'أدخل أو امسح رمز QR (مثال: QR_...)';

  @override
  String get validateCheckIn => 'تأكيد الدخول';

  @override
  String get checkOutByQr => 'تسجيل خروج بـ QR';

  @override
  String get manualCustomerCheckIn => 'دخول يدوي للعضو';

  @override
  String get accessGranted => 'تم السماح بالدخول';

  @override
  String get accessDenied => 'تم رفض الدخول';

  @override
  String get overCapacity => 'تجاوز السعة الاستيعابية';

  @override
  String get queuedOfflineTitle => 'تم الحفظ للمزامنة لاحقاً';

  @override
  String get queuedOfflineSubtitle =>
      'الاتصال غير متاح. تم حفظ العملية بأمان وستُرفع عند عودة الشبكة.';

  @override
  String get denialReason => 'السبب';

  @override
  String get attendanceHistory => 'سجل الحضور';

  @override
  String get filterByStatus => 'تصفية حسب الحالة';

  @override
  String get statusApproved => 'مقبول';

  @override
  String get statusRejected => 'مرفوض';

  @override
  String get statusOverCapacity => 'سعة مكتملة';

  @override
  String get methodQrCode => 'رمز QR';

  @override
  String get methodManualStaff => 'يدوي';

  @override
  String get checkedInAt => 'وقت الدخول';

  @override
  String get checkedOutAt => 'وقت الخروج';

  @override
  String get stillInside => 'بالداخل';

  @override
  String get noAttendanceRecords => 'لا توجد سجلات حضور';

  @override
  String get retrySync => 'إعادة إرسال الفاشل';

  @override
  String get clearSynced => 'مسح المتزامن';

  @override
  String get passportTitle => 'البطاقة الرقمية للعضو';

  @override
  String get selectMemberPrompt =>
      'اختر عضواً لعرض بطاقته الرقمية واشتراكاته وسجل حضوره';

  @override
  String get memberNumber => 'رقم العضوية';

  @override
  String get statusLabel => 'الحالة';

  @override
  String get qrPassTitle => 'بطاقة المرور الرقمية QR';

  @override
  String get qrPassValid => 'البطاقة فعالة';

  @override
  String get qrPassInvalid => 'البطاقة غير فعالة';

  @override
  String get rotateQrButton => 'تدوير رمز QR';

  @override
  String get qrRotatedSuccess => 'تم إصدار رمز QR جديد وإلغاء الرمز السابق';

  @override
  String get cachedOfflineBadge => 'نسخة مخزنة محلياً';

  @override
  String get noMemberSelected => 'اختر عضواً من القائمة';

  @override
  String get emergencyContact => 'جهة اتصال الطوارئ';

  @override
  String get branchLabel => 'الفرع المسجل';

  @override
  String get subscriptionsTitle => 'الاشتراكات';

  @override
  String get planLabel => 'الباقة';

  @override
  String get billingCycleLabel => 'دورة الفوترة';

  @override
  String get validityPeriod => 'فترة الصلاحية';

  @override
  String get nextBillingDate => 'الفاتورة القادمة';

  @override
  String get autoRenewLabel => 'تجديد تلقائي';

  @override
  String get yesLabel => 'نعم';

  @override
  String get noLabel => 'لا';

  @override
  String get freezeQuota => 'رصيد التجميد';

  @override
  String get pauseSubscription => 'تجميد';

  @override
  String get resumeSubscription => 'استئناف';

  @override
  String get cancelSubscription => 'إلغاء';

  @override
  String get pauseReasonHint => 'سبب تجميد الاشتراك';

  @override
  String get noSubscriptionsFound => 'لا توجد اشتراكات لهذا العضو';

  @override
  String get billingTitle => 'الفواتير والمدفوعات';

  @override
  String get invoicesTab => 'الفواتير';

  @override
  String get paymentsTab => 'المدفوعات';

  @override
  String get invoiceNumber => 'رقم الفاتورة';

  @override
  String get issueDate => 'تاريخ الإصدار';

  @override
  String get dueDate => 'تاريخ الاستحقاق';

  @override
  String get subtotal => 'المجموع الفرعي';

  @override
  String get taxAmount => 'الضريبة';

  @override
  String get discountAmount => 'الخصم';

  @override
  String get totalAmount => 'الإجمالي';

  @override
  String get paidAmount => 'المدفوع';

  @override
  String get remainingBalance => 'المتبقي';

  @override
  String get paymentMethod => 'طريقة الدفع';

  @override
  String get paidAt => 'تاريخ الدفع';

  @override
  String get noInvoicesFound => 'لا توجد فواتير';

  @override
  String get noPaymentsFound => 'لا توجد مدفوعات مسجلة';

  @override
  String get financialBreakdown => 'التفاصيل المالية';

  @override
  String get settingsTitle => 'مساحة العمل والتفضيلات';

  @override
  String get languageLabel => 'اللغة والاتجاه';

  @override
  String get englishLtr => 'English (LTR)';

  @override
  String get frenchLtr => 'Français (LTR)';

  @override
  String get arabicRtl => 'العربية (RTL)';

  @override
  String get biometricLockLabel => 'القفل البيومتري';

  @override
  String get biometricLockSubtitle =>
      'طلب بصمة الإصبع أو الوجه عند فتح الجلسة المحفوظة';

  @override
  String get serverUrlLabel => 'رابط الخادم';

  @override
  String get securityNotice =>
      'يتم تشفير رموز الوصول والتحديث داخل مخزن النظام الآمن.';
}
