# Matrixova — Master Architecture & Implementation Plan

Matrixova is a commercial-grade, multi-tenant SaaS operating platform designed for subscription and membership-driven organizations (Gyms, Fitness Centers, Sports Academies, Training Facilities, and extensible to future verticals).

This document details the complete end-to-end technical blueprint, domain models, database architecture, multi-tenancy model, security enforcement, API contracts, UI/UX design system, and phased development roadmap.

---

## 1. High-Level Architecture & System Topography

Matrixova is engineered as a **Clean Modular Monolith** with strong bounded contexts, ready for future service extraction if required, while avoiding premature distributed system complexity.

```mermaid
graph TD
    subgraph Client Layer
        Web[Angular Web App - Standalone / Design System]
        Mobile[Flutter Mobile App - iOS / Android / Tablet]
        Admin[Platform SuperAdmin Console]
    end

    subgraph API Gateway & Security Layer
        Filter[Tenant Context & Security Filter Chain]
        AuthToken[JWT Access & Refresh Token Evaluator]
        RBACOrchestrator[Permission & Feature Flag Evaluator]
    end

    subgraph Spring Boot 3 Modular Backend Core
        OrgCtx[Tenant Context Holder (ThreadLocal / Scoped)]
        
        subgraph Domains
            AuthDom[Auth & Identity Domain]
            OrgDom[Organization & Branch Domain]
            CustDom[Customer & Profile Domain]
            PlanSubDom[Plan, Subscription & State Machine Domain]
            PayInvDom[Payment, Gateway & Invoicing Domain]
            RenewDom[Renewal Engine & Scheduler Domain]
            AttDom[Attendance & QR Check-in Domain]
            NotifDom[Notification & Templating Domain]
            AuditDom[Audit Logging & Compliance Domain]
            DashDom[Dashboard & Analytics Domain]
        end
    end

    subgraph Storage & Infrastructure Layer
        Postgres[(PostgreSQL Multi-Tenant DB with Flyway)]
        Redis[(Redis Cache / Session / Rate Limiting)]
        Storage[(S3 / MinIO Object Storage for Docs & Photos)]
    end

    Client Layer -->|HTTPS / REST / JSON| Filter
    Filter --> AuthToken
    AuthToken --> RBACOrchestrator
    RBACOrchestrator --> OrgCtx
    OrgCtx --> Domains
    Domains --> Postgres
    Domains --> Redis
    Domains --> Storage
```

---

## 2. Multi-Tenancy & Tenant Isolation Architecture

### 2.1 Isolation Strategy
- **Discriminator Strategy**: `organization_id` (UUID) attached to all tenant-owned entities.
- **Tenant Context Extraction**: Extracted automatically in `TenantContextFilter` from the validated JWT token claims (or X-Tenant-Id validated against the authenticated user's organization memberships).
- **Backend Safety Net**:
  - `TenantContext` holder backed by `ThreadLocal`.
  - Base entity `@MappedSuperclass TenantAwareEntity` containing `organization_id`, `created_at`, `updated_at`, `created_by`, `updated_by`.
  - Spring Data JPA Hibernate Filter / Aspect / Specifications enforcing `WHERE organization_id = :currentTenantId` on all queries.
  - Zero trust for frontend-submitted `organization_id` fields in request payloads; tenant context is strictly server-resolved.

---

## 3. Database Schema Blueprint (PostgreSQL + Flyway)

### Key Relational Entities

```text
├── organizations (id, name, slug, status, logo_url, currency, timezone, tax_number, saas_plan, created_at, updated_at)
├── branches (id, organization_id, name, code, address, phone, email, is_active)
├── users (id, organization_id, email, password_hash, first_name, last_name, phone, is_active, email_verified, created_at)
├── roles (id, organization_id, name, description, is_system)
├── permissions (id, code, description, module)
├── role_permissions (role_id, permission_id)
├── user_roles (user_id, role_id)
├── customers (id, organization_id, branch_id, customer_number, first_name, last_name, email, phone, gender, dob, photo_url, status, qr_token, notes, created_at)
├── plans (id, organization_id, name, description, billing_cycle, interval_count, price, currency, grace_period_days, max_freezes_allowed, is_active)
├── subscriptions (id, organization_id, customer_id, plan_id, status, start_date, end_date, next_billing_date, auto_renew, paused_at, pause_resume_date, cancelled_at, cancel_reason)
├── subscription_history (id, subscription_id, from_status, to_status, reason, changed_by, created_at)
├── invoices (id, organization_id, customer_id, subscription_id, invoice_number, subtotal, tax_amount, discount_amount, total_amount, currency, status, due_date, paid_at, pdf_url)
├── payments (id, organization_id, invoice_id, customer_id, amount, currency, payment_method, status, gateway_transaction_id, paid_at, receipt_number)
├── attendances (id, organization_id, branch_id, customer_id, check_in_time, check_out_time, method, verified_by_user_id)
├── notification_templates (id, organization_id, event_type, channel, subject_template, body_template, is_active)
├── notifications (id, organization_id, recipient_id, channel, event_type, title, body, status, sent_at, failure_reason)
└── audit_logs (id, organization_id, user_id, action, entity_name, entity_id, old_value, new_value, ip_address, user_agent, created_at)
```

---

## 4. Subscription State Machine & Renewal Engine

### State Machine Lifecycle:
```text
                 ┌───────────────┐
                 │    PENDING    │
                 └───────┬───────┘
                         │ (Payment confirmed / Activated)
                         ▼
        ┌────────►  ACTIVE ◄────────┐
        │              │  ▲          │ (Resume)
        │              │  │          │
(Renew / Settle)       │  │ (Unpause)│
        │              ▼  │          │
        │        ┌────────┴───┐      │
        │        │   PAUSED   ├──────┘
        │        └────────────┘
        │              │
        │              ▼
        │        ┌────────────┐
        ├────────┤  EXPIRING  │ (Inside grace period / D-3 to D-0)
        │        └─────┬──────┘
        │              │ (Grace period ended without renewal)
        │              ▼
        │        ┌────────────┐
        ├────────┤  EXPIRED   │
        │        └────────────┘
        │
        │ (Manual / Policy cancellation)
        └───────►┌────────────┐
                 │ CANCELLED  │
                 └────────────┘
```

### Auto-Renewal Engine & Background Scheduler:
1. Daily batch job scans subscriptions where `next_billing_date <= today` and `auto_renew = true` and `status IN ('ACTIVE', 'EXPIRING')`.
2. Asynchronously initiates payment via configured Payment Gateway Adapter (Stripe / Stored Card / Token).
3. If successful: generates invoice, creates payment record, extends `end_date` and `next_billing_date`, updates state to `ACTIVE`, triggers `RENEWAL_SUCCESS` notification.
4. If failed: logs failure, schedules retry with exponential backoff (e.g., Retry 1 at +24h, Retry 2 at +72h, Retry 3 at +120h), shifts status to `EXPIRING`, alerts customer & management.

---

## 5. UI/UX Design System & Frontend Architecture (Angular)

### 5.1 Design Philosophy: "Matrixova Core"
- **Aesthetic**: Minimalist, data-dense yet breathable, hyper-polished SaaS (Stripe/Linear/Vercel grade).
- **Color Tokens**:
  - Primary Slate/Neutral: `#090d16` (Deep Obsidian background/canvas), `#121826` (Card/Surface), `#1e293b` (Borders/Dividers).
  - Accent / Vibrant: `#6366f1` (Matrixova Indigo), `#10b981` (Success Emerald), `#f59e0b` (Warning Amber), `#ef4444` (Danger Crimson), `#38bdf8` (Info Sky).
  - Typography: Modern clean sans-serif typography (`Inter` / `Outfit`), with distinct tabular numerals for financial and metric data.
- **Micro-Interactions**: Subtle glassmorphism, responsive hover states, smooth drawer/modal transitions, skeleton loaders for zero layout shift.
- **i18n & Multi-Locale**:
  - Full RTL/LTR switching for Arabic (`ar`), English (`en`), French (`fr`).
  - Dynamic currency formatting (`USD`, `EUR`, `MAD`, `SAR`, `AED`, etc.) and localized date/time formatting.

---

## 6. Mobile Application Architecture (Flutter)

- **Architecture**: Clean Architecture with Feature-first structure (`presentation`, `domain`, `data`, `core`).
- **Core Capabilities for Gym MVP**:
  - Fast Operator QR Code Scanner (instant check-in with sound/haptic feedback & customer subscription status badge).
  - Customer Self-Service Passport (Digital membership card with dynamic QR code, subscription status, attendance history, invoices).
  - Offline-resilient check-in queue with automatic synchronization once online.
  - Adaptive layouts for Mobile & Tablet/iPad with biometric login (`local_auth`).

---

## 7. Proposed Phased Implementation Roadmap

### Phase 1: Foundation & Scaffold Setup ✅
- Java 21 LTS, Spring Boot 3.3.3, Angular 18 Standalone, PostgreSQL 16.

### Phase 2: Identity & Multi-Tenancy Engine ✅
- Global user identity, BCrypt-12, JWT access tokens, atomic SHA-256 refresh token rotation with family breach detection, tenant context isolation, RBAC.

### Phase 3: Customer Management & CRM Domain ✅
- Customer entity, concurrency-safe sequential customer numbering (`MTR-000001`), cryptographically secure QR credentials, lifecycle states, Customer 360 profile.

### Phase 4: Subscription Engine & State Machine ✅
- Plans, plan features, commercial terms snapshotting, centralized state machine (`PENDING`, `ACTIVE`, `PAUSED`, `EXPIRING`, `EXPIRED`, `CANCELLED`), freeze/pause quota service, early resume unconsumed quota restoration, timeline history.

### Phase 5: Invoicing, Payments & Gateway Abstraction ✅
- Invoice & InvoiceItem aggregates, concurrency-safe sequential numbering (`INV-000001`), tax & discount handling, separate Payment & PaymentAttempt entities, Idempotency-Key enforcement (`uk_payment_attempts_idem`), vendor-agnostic PaymentProvider abstraction (`CashPaymentProvider`, `ManualCardPaymentProvider`, `BankTransferPaymentProvider`, `StripePaymentProvider`), multi-tenant REST APIs, Angular Billing module (invoices list, details view with financial breakdown, payment recording modal).

### Phase 6: Automated Billing, Scheduler & Dunning / Grace Period Engine ✅
- Background recurring scheduler (`@EnableScheduling`, `@Scheduled(cron = "0 0 1 * * ?")`), idempotent automated renewal on `next_billing_date`, multi-instance safe duplicate prevention via DB partial unique index `(subscription_id, billing_period_start)`, multi-stage dunning retry logic with exponential backoff (24h, 48h, 72h), grace period tracking, automatic invoice transition to `OVERDUE`, subscription suspension upon dunning exhaustion, Angular Billing Automation & Dunning UI.

### Phase 7: Attendance & Real-Time QR Check-in ✅
- Opaque QR token verification, `AccessRuleEvaluator` (customer lifecycle, subscription validity, branch status, capacity limits), rapid scan idempotency (15s cooldown), live occupancy tracking, event abstraction (`AttendanceEventPublisher`), multi-tenant REST APIs, and Angular Attendance Dashboard.

### Phase 8: Flutter Mobile Application & Integration Verification
- Mobile operator check-in scanner & member digital passport with dynamic QR card.

---

## Verification Plan

### Automated & Unit Tests
- Backend: JUnit 5 & MockMvc tests for tenant isolation, subscription state transitions, and JWT security filter.
- Web: Jasmine/Karma or Angular component unit tests for key services and state managers.
- Mobile: Flutter unit & widget tests for auth and QR processing.

### Manual Verification Flows
1. **Tenant Onboarding & User Registration**: Register Organization A and Organization B, verify isolation.
2. **Customer & Plan Lifecycle**: Create plans, enroll customer, trigger activation, test pause/resume/expiration.
3. **QR Check-in Flow**: Generate customer QR code, scan from mobile/web check-in terminal, verify attendance record.
4. **Localization & UX Check**: Switch between English (LTR) and Arabic (RTL) across dashboards and forms.
