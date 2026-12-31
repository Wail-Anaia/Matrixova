# Matrixova — System Architecture Specification

## 1. Architectural Philosophy & Style
Matrixova is engineered as a **Modular Monolith** adhering to Domain-Driven Design (DDD) and Clean Architecture principles. It delivers commercial SaaS velocity while preventing distributed system overhead, network latency, and eventual consistency traps.

```text
                                  ┌──────────────────────────────────────────────┐
                                  │            Client Presentation Layer         │
                                  │  Angular Web (Standalone) / Flutter Mobile   │
                                  └──────────────────────┬───────────────────────┘
                                                         │ HTTPS / JSON REST / Bearer JWT
                                                         ▼
                                  ┌──────────────────────────────────────────────┐
                                  │          Security & Multi-Tenant Gateway     │
                                  │    • JwtAuthenticationFilter                 │
                                  │    • TenantContextFilter (Resolves Tenant)   │
                                  │    • PermissionAuthorizationManager          │
                                  └──────────────────────┬───────────────────────┘
                                                         │
                                                         ▼
┌─────────────────────────────────────────────────────────────────────────────────────────────────────────────────┐
│                                       Spring Boot Application Core Context                                      │
│                                                                                                                 │
│  ┌───────────────────────┐  ┌───────────────────────┐  ┌───────────────────────┐  ┌──────────────────────────┐  │
│  │     Identity & Auth   │  │   Tenant & Branch     │  │   Customer & CRM      │  │  Plan & Subscription     │  │
│  │   • Tokens & Creds    │  │   • Organizations     │  │   • Profiles & Pass   │  │  • State Machine         │  │
│  │   • Memberships       │  │   • Hierarchy         │  │   • History           │  │  • Freeze / Resume       │  │
│  └───────────┬───────────┘  └───────────┬───────────┘  └───────────┬───────────┘  └────────────┬─────────────┘  │
│              │                          │                          │                           │                │
│  ┌───────────┴───────────┐  ┌───────────┴───────────┐  ┌───────────┴───────────┐  ┌────────────┴─────────────┐  │
│  │    Payment & Billing  │  │   Renewal & Scheduler │  │   Attendance & QR     │  │  Notification & Comms    │  │
│  │   • Invoicing         │  │   • Auto-Renewal Job  │  │   • Check-in Terminal │  │  • Templates & Events    │  │
│  │   • Gateway Adapters  │  │   • Retry Policies    │  │   • QR Verification   │  │  • Channel Dispatcher    │  │
│  └───────────┬───────────┘  └───────────┬───────────┘  └───────────┬───────────┘  └────────────┬─────────────┘  │
│              │                          │                          │                           │                │
│              └──────────────────────────┼──────────────────────────┴───────────────────────────┘                │
│                                         ▼                                                                       │
│                      ┌──────────────────────────────────────┐                                                   │
│                      │    Application Event Bus (Async)     │                                                   │
│                      └──────────────────┬───────────────────┘                                                   │
│                                         ▼                                                                       │
│  ┌───────────────────────────────────────────────────────────────────────────────────────────────────────────┐  │
│  │                                          Shared Infrastructure Core                                       │  │
│  │   • TenantContext (ThreadLocal)   • Hibernate TenantFilter   • AuditLogInterceptor   • GlobalExceptionHandler     │  │
│  └───────────────────────────────────────────────────────────────────────────────────────────────────────────┘  │
└────────────────────────────────────────────────┬────────────────────────────────────────────────────────────────┘
                                                 │
                        ┌────────────────────────┼────────────────────────┐
                        ▼                        ▼                        ▼
             ┌─────────────────────┐  ┌─────────────────────┐  ┌─────────────────────┐
             │ PostgreSQL Database │  │ Redis Cache / Queue │  │ S3 / Object Storage │
             │  (Flyway Migrated)  │  │   (Session / Locks) │  │  (Docs, Photos, PDF)│
             └─────────────────────┘  └─────────────────────┘  └─────────────────────┘
```

---

## 2. Domain Decomposition & Package Structure

```text
backend/src/main/java/com/matrixova/
├── auth/                       # Authentication, tokens, MFA, session revocation
├── identity/                   # Users, credentials, global profiles
├── organization/               # Organizations, branches, settings, branding
├── membership/                 # Multi-org memberships, user-organization-role associations
├── rbac/                       # Roles, permissions, system permission matrix
├── customer/                   # Customer profiles, contacts, notes, documents
├── plan/                       # Organization plans, billing cycles, pricing rules
├── subscription/               # Subscription lifecycle, state transitions, freezes
├── payment/                    # Invoices, payments, payment attempts, gateway abstraction
├── renewal/                    # Auto-renewal engine, scheduler, retry policy
├── attendance/                 # Gym check-in/out, QR tokens, capacity monitoring
├── notification/               # Multi-channel dispatcher, templates, preferences
├── audit/                      # Compliance auditing, entity mutations, security events
├── saas/                       # Platform-level SaaS plans, organization billing, feature flags
└── shared/                     # Cross-cutting concerns
    ├── domain/                 # BaseEntity, TenantAwareEntity, AggregateRoot
    ├── exception/              # BusinessException, ResourceNotFoundException, AccessDeniedException
    ├── security/               # SecurityUtils, CurrentUser, CurrentTenant
    ├── multitenancy/           # TenantContext, TenantFilter, TenantInterceptor
    └── dto/                    # ApiResponse<T>, PageResponse<T>, ErrorResponse
```

---

## 3. Communication & Decoupling Patterns

1. **Synchronous Boundary Enforcements**:
   - Domains interact via clean Java Interfaces (`CustomerReaderService`, `SubscriptionManagementService`, `InvoiceGenerator`).
   - Domain A never imports the internal Entity or Repository of Domain B directly; only DTOs and public Service interfaces.
2. **Asynchronous Decoupling via Spring Application Events**:
   - `SubscriptionRenewedEvent`
   - `PaymentAttemptFailedEvent`
   - `CustomerCheckedInEvent`
   - `SubscriptionExpiringEvent`
   - Handlers are marked `@Async` with dedicated thread pool executors to prevent HTTP request blocking.
3. **Transactional Outbox / Idempotency**:
   - Events affecting financial state or external notifications write an outbox record within the primary database transaction to guarantee reliable delivery.
