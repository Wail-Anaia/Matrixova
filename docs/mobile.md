# Matrixova — Flutter Mobile Architecture & Client Specification

## 1. Architectural Style & Layering
The Flutter mobile application (`Flutter 3.47.0`, `Dart 3.13.0`) follows **Feature-First Clean Architecture** with MVVM (`ChangeNotifier` ViewModels + `ListenableBuilder` Views + Repository/Service Data Layer):

```text
mobile/lib/
├── core/
│   ├── config/           # Environment-configurable API baseUrl & responsive breakpoints
│   ├── errors/           # RFC 7807 ErrorResponse parser (`ApiException`) & network classification
│   ├── network/          # Dio HTTP client, Bearer JWT + server-verified X-Organization-Id, single-flight refresh rotation
│   ├── storage/          # `FlutterSecureStorage` (JWT tokens, org ID, offline queue, cached passport) + non-sensitive `PreferencesService`
│   ├── theme/            # Obsidian Matrixova Color Scheme, Material 3 `AppTheme`
│   ├── utils/            # Pure-Dart CSPRNG UUIDv4 generator (`generateUuidV4`)
│   └── widgets/          # Shared `StatusBadge`
├── l10n/                 # Official Flutter `gen_l10n` localization (`app_en.arb`, `app_fr.arb`, `app_ar.arb` with RTL)
└── features/
    ├── auth/             # Login, Biometric unlock (`local_auth`), session restoration & logout
    ├── organization/     # Multi-org switching (verified server-side via `/auth/me`) & Branch selection
    ├── member_pass/      # Searchable customer directory, Customer 360, `qr_flutter` digital pass, QR rotation, encrypted offline snapshot
    ├── subscriptions/    # Subscription terms, status badges, freeze quota display, pause/resume controls
    ├── payments/         # Invoices & Payments list, status filters, financial breakdown sheet/split panel
    ├── attendance/       # Live occupancy gauge, on-premises checkout, encrypted offline queue & single-flight sync worker
    ├── scanner/          # Camera QR scanner (`mobile_scanner`), manual QR entry/checkout, attendance history, sync queue view
    ├── settings/         # Org/Branch switchers, runtime EN/FR/AR RTL switcher, biometric lock toggle, sign out
    └── shell/            # Responsive adaptive shell (`LayoutBuilder` at 600dp breakpoint)
```

---

## 2. Adaptive Screen Form Factors (`600dp` Breakpoint)
1. **Phones (`< 600dp` width)**:
   - Bottom `NavigationBar` (`Dashboard`, `Scanner`, `Passport`, `Billing`, `Settings`) + quick-scan `FloatingActionButton` on Dashboard.
   - Modal bottom sheet for invoice financial breakdown; single-column directory-to-detail flow for Member Digital Passport.
2. **Tablets (`>= 600dp` width)**:
   - Persistent `NavigationRail` along the leading edge (respecting RTL/LTR directionality).
   - Master-detail split layouts for Member Digital Passport (directory + QR/subscriptions/attendance pane) and Billing (invoices list + financial breakdown pane), and 2-column Dashboard / Scanner cards.

---

## 3. Security & Refresh Token Rotation
- **Zero-Trust Tenant Context**: JWT access and refresh tokens are stored exclusively in OS Keychain / Android EncryptedSharedPreferences via `FlutterSecureStorage` (`SecureStorageService`). Non-sensitive UI state (`locale`, `activeBranchId`, `biometricEnabled`, `apiBaseUrl`) is stored in `SharedPreferences`.
- **Single-Flight Token Refresh**: `ApiClient` coalesces concurrent `401 Unauthorized` responses onto a single `POST /auth/refresh-token` request via a shared `Completer<bool>` so parallel requests do not trigger backend token-family breach invalidation. If refresh fails, local credentials are cleared and the user is returned to login.
- **Tenant Switching**: Selecting an organization sends `X-Organization-Id` and immediately verifies membership server-side via `GET /auth/me`, reverting cleanly if denied.

---

## 4. Offline-Resilient Check-In Queue (`OfflineAttendanceQueue`)
1. When connectivity drops (`ApiException.isNetworkError`), operator QR check-ins, manual member check-ins, and check-outs are persisted in `FlutterSecureStorage` (`matrixova_offline_attendance_queue`) with a unique `clientEventId` (UUIDv4) and status `pendingSync`.
2. Rapid duplicate QR scans at the same branch within 15 seconds are deduplicated before queueing.
3. Upon connectivity restoration or manual sync trigger, `OfflineAttendanceQueue.syncPending()` processes items sequentially under a single-flight lock:
   - Network failures keep items `pendingSync` without burning retry quota.
   - `401 Unauthorized` halts sync so token refresh/re-login runs first.
   - Deterministic `4xx` server rejections mark items `failed` with diagnostic details; transient `5xx` errors increment `retryCount` up to `maxRetries = 5`.
   - Backend rapid-scan cooldown (`15s`) and open-session idempotency prevent duplicate check-ins on replay.

---

## 5. Platform Notes
- **Android**: Configured in `mobile/android/` with `INTERNET`, `CAMERA`, and `USE_BIOMETRIC` permissions, `minSdk >= 21`, and `FlutterFragmentActivity` for `local_auth`.
- **iOS**: Configured in `mobile/ios/` (`NSCameraUsageDescription`, `NSFaceIDUsageDescription`). Compiling iOS binaries requires macOS + Xcode and cannot be executed on Windows hosts.
