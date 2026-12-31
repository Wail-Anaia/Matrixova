// ignore: unused_import
import 'package:intl/intl.dart' as intl;
import 'app_localizations.dart';

// ignore_for_file: type=lint

/// The translations for French (`fr`).
class AppLocalizationsFr extends AppLocalizations {
  AppLocalizationsFr([String locale = 'fr']) : super(locale);

  @override
  String get appTitle => 'Matrixova';

  @override
  String get navDashboard => 'Tableau';

  @override
  String get navScanner => 'Scanner';

  @override
  String get navPassport => 'Passeport';

  @override
  String get navBilling => 'Facturation';

  @override
  String get navSettings => 'Paramètres';

  @override
  String get retryAction => 'Réessayer';

  @override
  String get refreshAction => 'Actualiser';

  @override
  String get cancelAction => 'Annuler';

  @override
  String get confirmAction => 'Confirmer';

  @override
  String get saveAction => 'Enregistrer';

  @override
  String get closeAction => 'Fermer';

  @override
  String get syncNowAction => 'Synchroniser';

  @override
  String get allFilter => 'Tous';

  @override
  String get searchHint => 'Rechercher membre, numéro ou e-mail...';

  @override
  String get loadingLabel => 'Chargement...';

  @override
  String get unknownLabel => 'Inconnu';

  @override
  String get activeLabel => 'Actif';

  @override
  String get offlineLabel => 'Hors ligne';

  @override
  String get onlineLabel => 'En ligne';

  @override
  String get pendingSyncLabel => 'En attente';

  @override
  String get syncedLabel => 'Synchronisé';

  @override
  String get loginTitle => 'Accès Matrixova';

  @override
  String get loginSubtitle =>
      'Connectez-vous pour gérer les membres, présences, abonnements et factures';

  @override
  String get emailLabel => 'E-mail professionnel';

  @override
  String get passwordLabel => 'Mot de passe';

  @override
  String get apiEndpointLabel => 'URL de l\'API';

  @override
  String get signInButton => 'Se connecter';

  @override
  String get signingIn => 'Connexion...';

  @override
  String get biometricUnlock => 'Déverrouillage biométrique';

  @override
  String get biometricReason =>
      'Authentifiez-vous pour déverrouiller votre session Matrixova';

  @override
  String get logoutButton => 'Se déconnecter';

  @override
  String get selectOrganization => 'Choisir l\'organisation';

  @override
  String get selectBranch => 'Choisir la succursale';

  @override
  String get activeOrganization => 'Organisation';

  @override
  String get activeBranch => 'Succursale active';

  @override
  String get noBranchesAvailable =>
      'Aucune succursale configurée pour cette organisation';

  @override
  String get sessionExpiredMessage =>
      'Votre session a expiré. Veuillez vous reconnecter.';

  @override
  String get invalidCredentials => 'E-mail ou mot de passe invalide';

  @override
  String get dashboardTitle => 'Opérations sur site';

  @override
  String get currentOccupancy => 'Occupation actuelle';

  @override
  String get capacityStatus => 'État de capacité';

  @override
  String get admissionsOpen => 'Admissions ouvertes';

  @override
  String get capacityExceeded => 'Capacité dépassée';

  @override
  String get activeOnPremises => 'Présents sur place';

  @override
  String get liveAttendees => 'Présents en direct';

  @override
  String get checkOutButton => 'Sortie';

  @override
  String get noLiveAttendees =>
      'Aucun membre actuellement présent dans cette succursale';

  @override
  String pendingOfflineQueue(int count) {
    String _temp0 = intl.Intl.pluralLogic(
      count,
      locale: localeName,
      other: '$count passages hors ligne à synchroniser',
      one: '1 passage hors ligne à synchroniser',
      zero: 'Aucun événement hors ligne en attente',
    );
    return '$_temp0';
  }

  @override
  String get syncQueueNow => 'Synchroniser la file';

  @override
  String syncCompleteMessage(int count) {
    return '$count événements de présence synchronisés';
  }

  @override
  String get syncInProgress => 'Synchronisation...';

  @override
  String get scannerTitle => 'Contrôle d\'accès';

  @override
  String get scannerSubtitle =>
      'Scannez le QR du membre ou saisissez le jeton manuellement';

  @override
  String get cameraScannerTab => 'Caméra QR';

  @override
  String get manualEntryTab => 'Saisie manuelle';

  @override
  String get qrTokenHint => 'Saisir ou scanner le jeton QR (ex. QR_...)';

  @override
  String get validateCheckIn => 'Valider l\'entrée';

  @override
  String get checkOutByQr => 'Sortie par QR';

  @override
  String get manualCustomerCheckIn => 'Entrée manuelle membre';

  @override
  String get accessGranted => 'Accès autorisé';

  @override
  String get accessDenied => 'Accès refusé';

  @override
  String get overCapacity => 'Capacité maximale atteinte';

  @override
  String get queuedOfflineTitle => 'Mis en file hors ligne';

  @override
  String get queuedOfflineSubtitle =>
      'Réseau indisponible. Enregistré de façon sécurisée pour synchronisation.';

  @override
  String get denialReason => 'Motif';

  @override
  String get attendanceHistory => 'Historique des présences';

  @override
  String get filterByStatus => 'Filtrer par statut';

  @override
  String get statusApproved => 'Approuvé';

  @override
  String get statusRejected => 'Refusé';

  @override
  String get statusOverCapacity => 'Surcharge';

  @override
  String get methodQrCode => 'Code QR';

  @override
  String get methodManualStaff => 'Personnel';

  @override
  String get checkedInAt => 'Entrée';

  @override
  String get checkedOutAt => 'Sortie';

  @override
  String get stillInside => 'Présent';

  @override
  String get noAttendanceRecords => 'Aucun enregistrement de présence';

  @override
  String get retrySync => 'Réessayer l\'envoi';

  @override
  String get clearSynced => 'Effacer synchronisés';

  @override
  String get passportTitle => 'Passeport numérique membre';

  @override
  String get selectMemberPrompt =>
      'Sélectionnez un membre pour consulter son passeport, ses abonnements et ses présences';

  @override
  String get memberNumber => 'Membre N°';

  @override
  String get statusLabel => 'Statut';

  @override
  String get qrPassTitle => 'Passeport QR opaque';

  @override
  String get qrPassValid => 'Passeport actif';

  @override
  String get qrPassInvalid => 'Passeport inactif';

  @override
  String get rotateQrButton => 'Renouveler le QR';

  @override
  String get qrRotatedSuccess => 'Jeton QR renouvelé et ancien jeton révoqué';

  @override
  String get cachedOfflineBadge => 'Passeport en cache';

  @override
  String get noMemberSelected => 'Sélectionnez un membre dans le répertoire';

  @override
  String get emergencyContact => 'Contact d\'urgence';

  @override
  String get branchLabel => 'Succursale principale';

  @override
  String get subscriptionsTitle => 'Abonnements';

  @override
  String get planLabel => 'Formule';

  @override
  String get billingCycleLabel => 'Cycle de facturation';

  @override
  String get validityPeriod => 'Période de validité';

  @override
  String get nextBillingDate => 'Prochaine facture';

  @override
  String get autoRenewLabel => 'Renouvellement auto';

  @override
  String get yesLabel => 'Oui';

  @override
  String get noLabel => 'Non';

  @override
  String get freezeQuota => 'Quota de gel';

  @override
  String get pauseSubscription => 'Suspendre';

  @override
  String get resumeSubscription => 'Reprendre';

  @override
  String get cancelSubscription => 'Résilier';

  @override
  String get pauseReasonHint => 'Motif de suspension de l\'abonnement';

  @override
  String get noSubscriptionsFound => 'Aucun abonnement trouvé pour ce membre';

  @override
  String get billingTitle => 'Factures & Paiements';

  @override
  String get invoicesTab => 'Factures';

  @override
  String get paymentsTab => 'Paiements';

  @override
  String get invoiceNumber => 'Facture N°';

  @override
  String get issueDate => 'Émission';

  @override
  String get dueDate => 'Échéance';

  @override
  String get subtotal => 'Sous-total';

  @override
  String get taxAmount => 'Taxes';

  @override
  String get discountAmount => 'Remise';

  @override
  String get totalAmount => 'Total';

  @override
  String get paidAmount => 'Payé';

  @override
  String get remainingBalance => 'Solde restant';

  @override
  String get paymentMethod => 'Méthode';

  @override
  String get paidAt => 'Payé le';

  @override
  String get noInvoicesFound => 'Aucune facture trouvée';

  @override
  String get noPaymentsFound => 'Aucun paiement enregistré';

  @override
  String get financialBreakdown => 'Détail financier';

  @override
  String get settingsTitle => 'Espace & Préférences';

  @override
  String get languageLabel => 'Langue et sens d\'écriture';

  @override
  String get englishLtr => 'English (LTR)';

  @override
  String get frenchLtr => 'Français (LTR)';

  @override
  String get arabicRtl => 'العربية (RTL)';

  @override
  String get biometricLockLabel => 'Verrouillage biométrique';

  @override
  String get biometricLockSubtitle =>
      'Exiger empreinte ou Face ID pour reprendre la session';

  @override
  String get serverUrlLabel => 'Adresse du serveur';

  @override
  String get securityNotice =>
      'Les jetons JWT et de rafraîchissement sont chiffrés dans le trousseau système.';
}
