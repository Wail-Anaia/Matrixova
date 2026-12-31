# Matrixova Development Status

## Current Phase
Phase 7 — Attendance & Real-Time QR Check-in (COMPLETED & VERIFIED)

## Completed
- **Phase 1: Full Foundation & Toolchain Verification**
  - Java 21 LTS (`Microsoft.OpenJDK.21`) + Spring Boot 3.3.3 + JPA + Security + Flyway
  - Angular 18 Standalone + Obsidian design system + RTL/LTR directionality
  - Flutter Mobile Clean Architecture scaffold
  - PostgreSQL 16 Docker Compose, environment setup
- **Phase 2: Identity & Multi-Tenancy Architecture**
  - Global user identity, BCrypt-12, JWT access tokens (15m), SHA-256 refresh tokens (30d)
  - Atomic token rotation (`revokeAndReplaceAtomic`) with breach-detection family invalidation
  - Decoupled `OrganizationMembership` supporting multi-org ownership and granular RBAC
  - Server-side tenant isolation (`TenantContext`, `TenantContextFilter`, `SecurityUtils`)
- **Phase 3: Customer Management & CRM Domain**
  - Flyway migration `V3` & `V3_1` with `organization_sequences` for concurrency-safe numbering
  - `Customer` entity & `CustomerAddress` with strict tenant scoping (`TenantBaseEntity`)
  - Concurrency-safe customer number generator (`MTR-000001`, `MTR-000002`)
  - Cryptographically secure opaque QR token generation and rotation (`QR_...`)
  - Controlled lifecycle states (`ACTIVE`, `INACTIVE`, `SUSPENDED`, `ARCHIVED`) with soft archival
  - Database-side dynamic multi-criteria search with pagination & sorting (`CustomerSpecifications`)
  - Customer 360 profile endpoint (`/api/v1/customers/{id}/360`)
- **Phase 4: Subscription Engine & State Machine**
  - Flyway migration `V4_1` adding commercial terms snapshot fields and lookup indexes
  - Generic `Plan` & `PlanFeature` domain supporting custom billing cycles (`DAILY`, `WEEKLY`, `MONTHLY`, `QUARTERLY`, `ANNUAL`, `CUSTOM`)
  - `Subscription` aggregate with commercial terms snapshot (`price`, `currency`, `billingCycle`, `durationDays`, `maxFreezesAllowed`, `maxFreezeDaysTotal`, `gracePeriodDays`)
  - Formal centralized state machine (`PENDING`, `ACTIVE`, `PAUSED`, `EXPIRING`, `EXPIRED`, `CANCELLED`) with `SubscriptionStateMachine`
  - Append-only `SubscriptionHistory` tracking all transitions, reasons, actors, and timestamps
  - Inclusive date semantics rule (`startDate` and `endDate` are both inclusive)
  - `SubscriptionFreezeService` with quota enforcement (`maxFreezesAllowed`, `maxFreezeDaysTotal`), atomic date extensions, and early resume unconsumed quota restoration
  - Dynamic server-side search and filtering (`SubscriptionSpecifications`)
- **Phase 5: Invoicing, Payments & Gateway Abstraction**
  - Flyway migration `V5_1` with compound indexes for high-throughput billing and payment lookups
  - Decoupled `Invoice` + `InvoiceItem` aggregate with sequential invoice numbering (`INV-000001`) via pessimistic row locks
  - Subtotal, tax, discount, total, paid, and remaining balance calculations with 2-decimal-place `BigDecimal` precision
  - Separate `Payment` and `PaymentAttempt` entities supporting multiple payment attempts per invoice
  - Strict Idempotency Key enforcement (`uk_payment_attempts_idem`) returning cached payment on duplicate requests and preventing double-charging
  - Provider-agnostic `PaymentProvider` interface with runtime `PaymentProviderRegistry`
  - Implementation of `CashPaymentProvider`, `ManualCardPaymentProvider`, `BankTransferPaymentProvider`, and `StripePaymentProvider` (gateway adapter mock)
  - State machine transitions (`ISSUED` -> `PARTIALLY_PAID` -> `PAID`, `VOID`, `OVERDUE`)
  - Voiding rules preventing cancellation of already paid or partially settled invoices
  - REST endpoints:
    - `/api/v1/invoices` (`GET`, `POST`, `GET /{id}`, `POST /{id}/void`)
    - `/api/v1/payments` (`GET`, `POST`, `GET /{id}`, `GET /invoice/{invoiceId}`)
  - Angular Web Billing Module:
    - Invoices table with status filters (`ISSUED`, `PARTIALLY_PAID`, `PAID`, `OVERDUE`, `VOID`), search, and pagination
    - Interactive `InvoiceDetailComponent` with printable commercial billing layout and financial breakdown
    - Embedded `PaymentModalComponent` supporting immediate cash, card, and wire settlements with live balance validation
    - Payment history timeline on invoice view
- **Phase 6: Automated Billing, Scheduler & Dunning / Grace Period Engine**
  - Flyway migration `V6` with `billing_runs`, `dunning_cases`, and DB partial unique index `uk_invoices_sub_period` on `(subscription_id, billing_period_start)`
  - Background scheduler (`@EnableScheduling`, `@Scheduled(cron = "0 0 1 * * ?")`) cleanly decoupled from business logic
  - Idempotent recurring billing engine (`RecurringBillingService`) calculating billing intervals, generating sequential invoices, attempting auto-payments, and advancing subscription periods
  - Multi-stage Dunning & Grace Period Engine (`DunningEngineService`):
    - Exponential backoff retry logic (24h, 48h, 72h)
    - Automatic state transitions: `OPEN` -> `RETRYING` -> `IN_GRACE_PERIOD` -> `EXHAUSTED` / `RESOLVED`
    - Invoices transitioning to `OVERDUE` and subscriptions suspended (`PAUSED`) upon dunning exhaustion
    - Automatic dunning case resolution when manual or external payment is completed
  - REST automation endpoints (`/api/v1/billing/automation`):
    - `POST /run` (immediate trigger with optional targetDate)
    - `GET /runs` (audit log of batch executions)
    - `GET /dunning` (active dunning case queue with status filtering)
    - `POST /dunning/{id}/retry` (manual charge re-attempt)
  - Angular Billing Automation & Dunning UI:
    - Summary metrics (Total Invoiced, Successful Collections, Active Dunning Cases, Overdue Invoices)
    - Tabs for Execution History and Active Dunning Cases with retry progress bars and one-click retry triggers
- **Phase 7: Attendance & Real-Time QR Check-in**
  - Flyway migration `V7__attendance_enhancements.sql` adding `capacity` to `branches` and active occupancy/lookup indexes (`idx_attendances_active_occupancy`, `idx_attendances_org_cust_recent`, `idx_attendances_org_status_time`)
  - `Attendance` aggregate (`AttendanceMethod`, `AttendanceStatus`, `AttendanceRejectionReason`) with strict `TenantBaseEntity` scoping
  - Zero-trust opaque `qrToken` check-in/check-out resolving tenant server-side via `SecurityUtils.getRequiredTenantId()` (cross-tenant/invalid QR tokens rejected as `INVALID_QR_TOKEN`)
  - Decoupled `AccessRuleEvaluator` validating customer status (`INACTIVE`, `SUSPENDED`, `ARCHIVED`), branch status (`BRANCH_INACTIVE`), active/expiring subscription dates (`SUBSCRIPTION_PAUSED`, `SUBSCRIPTION_NOT_STARTED`, `SUBSCRIPTION_EXPIRED`, `NO_ACTIVE_SUBSCRIPTION`), and branch capacity (`CAPACITY_EXCEEDED` -> `OVER_CAPACITY`)
  - 15-second rapid-scan cooldown and open-session idempotency guard
  - Real-time occupancy endpoint (`/api/v1/attendance/occupancy/{branchId}`) and `AttendanceEventPublisher` domain event abstraction
  - Multi-tenant REST APIs under `/api/v1/attendance` (`/check-in/qr`, `/check-in/manual`, `/{id}/check-out`, `/check-out/qr`, `/live`, `/occupancy/{branchId}`, `/history`)
  - Angular Attendance Dashboard (`AttendanceDashboardComponent`) with branch selector, live occupancy gauge, fast QR terminal, scan result banner, live attendees checkout list, and filtered/paginated attendance history

## Verified
- **Backend Test Suite**: **31/31 tests passing (100% green, 0 failures, 0 skipped)** on Java 21 LTS:
  - `AttendanceIntegrationTests` (5 tests: QR check-in/rapid-scan idempotency/checkout, checkout by QR token, cross-tenant & invalid QR denial, customer status & paused/resumed subscription rules, branch capacity enforcement & occupancy/history tracking)
  - `AutomatedBillingIntegrationTests` (4 tests)
  - `BillingIntegrationTests` (5 tests)
  - `SubscriptionIntegrationTests` (4 tests)
  - `CustomerIntegrationTests` (5 tests)
  - `AuthIntegrationTests` (6 tests)
  - `MultiTenantIsolationTests` (1 test)
  - `MatrixovaApplicationTests` (1 test)
- **Web Frontend Build**:
  - `npm --prefix web run build` completed with **0 errors and 0 warnings** (`web/dist/matrixova-web`).

## In Progress
- Ready for Phase 8 — Flutter Mobile Application & Integration Verification.

## Next Task
- **Phase 8 — Flutter Mobile Application & Integration Verification**:
  - Mobile operator check-in QR scanner
  - Member digital passport with dynamic QR card
  - Offline-resilient check-in sync and Flutter tests
