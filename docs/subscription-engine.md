# Matrixova — Subscription Engine & State Machine Specification

## 1. Executive Summary & Domain Vision
Matrixova features a generic, multi-tenant commercial subscription engine designed for memberships and recurring billing across gyms, sports academies, clubs, courses, training centers, and recurring service organizations.

---

## 2. Core Domain Architecture

```
Organization (Tenant)
    ↓
Plan (Catalog Offering)
    ↓ (commercial snapshot on creation)
Subscription (Active Contract)
    ├── Customer (Tenant-Scoped Member)
    ├── SubscriptionFreeze (Auditable Quotas & Duration Extensions)
    └── SubscriptionHistory (Append-Only State Transition Log)
```

---

## 3. Formal State Machine

### 3.1 Lifecycle States
- **`PENDING`**: Subscription is created and awaiting scheduled start or initial settlement.
- **`ACTIVE`**: Subscription is in force, access is granted to premises/classes.
- **`PAUSED`**: Subscription is temporarily frozen, access is halted, validity end date is extended.
- **`EXPIRING`**: Subscription has passed its primary `endDate` but remains within `gracePeriodDays` (limited access / reminder state).
- **`EXPIRED`**: Subscription has exceeded primary duration and grace period (Terminal State).
- **`CANCELLED`**: Subscription was cancelled by customer or operator (Terminal State).

### 3.2 Valid State Transitions
```
                ┌──────────────┐
                │   PENDING    │
                └──────┬───────┘
                       │
             ┌─────────┴─────────┐
             ▼                   ▼
      ┌──────────────┐    ┌──────────────┐
      │    ACTIVE    │    │  CANCELLED   │◄───┐
      └──┬───┬───┬───┘    └──────────────┘    │
         │   │   │                            │
   ┌─────┘   │   └───────────────┐            │
   ▼         ▼                   ▼            │
┌──────┐ ┌──────────────┐ ┌──────────────┐    │
│PAUSED│ │   EXPIRING   │ │   EXPIRED    │    │
└──┬───┘ └───┬──────┬───┘ └──────────────┘    │
   │         │      │                         │
   └─────────┴──────┴─────────────────────────┘
```

All transitions are enforced by the centralized `SubscriptionStateMachine` and automatically record an immutable `SubscriptionHistory` record.

---

## 4. Inclusive Date Semantics Rule
- **Rule**: All `startDate` and `endDate` boundaries are **inclusive**.
- **1 Day Subscription**: Starts `2026-09-01`, Ends `2026-09-01` (1 inclusive day).
- **7 Days Subscription**: Starts `2026-09-01`, Ends `2026-09-07` (7 inclusive days).
- **Monthly Subscription (1 Month)**: Starts `2026-09-01`, Ends `2026-09-30` (calculated as `startDate.plusMonths(1).minusDays(1)`).
- **Month-End Boundary**: Starts `2026-01-31`, Ends `2026-02-28` (or Feb 29 on leap years).
- **Next Billing Date**: `endDate.plusDays(1)`.
- **Grace Period End Date**: `endDate.plusDays(gracePeriodDays)`.

---

## 5. Commercial Terms Snapshotting (Financial Integrity)
When a subscription is created, it captures an immutable commercial terms snapshot:
- `price` (PostgreSQL `NUMERIC(12, 2)`, Java `BigDecimal`)
- `currency` (ISO 3-letter code, e.g. `USD`, `EUR`, `MAD`, `SAR`)
- `billingCycle` (`DAILY`, `WEEKLY`, `MONTHLY`, `QUARTERLY`, `ANNUAL`, `CUSTOM`)
- `intervalCount` and `durationDays`
- `maxFreezesAllowed` and `maxFreezeDaysTotal`
- `gracePeriodDays`

**Financial Invariant**: Future plan price modifications or quota adjustments in the organization catalog will **never** alter or corrupt existing historical subscriptions.

---

## 6. Freeze / Pause Engine & Quotas

### 6.1 Quota Policies
- `maxFreezesAllowed`: Maximum number of separate pause events permitted during the subscription duration.
- `maxFreezeDaysTotal`: Cumulative cap on total frozen days across all pause events.

### 6.2 Atomic Date Extension
When a pause of $Y$ days occurs (`freezeDays = ChronoUnit.DAYS.between(startDate, endDate) + 1`):
1. Subscription `endDate` is extended by $Y$ days (`endDate = endDate.plusDays(Y)`).
2. Subscription `gracePeriodEndDate` is extended by $Y$ days.
3. `freezeCountUsed += 1` and `freezeDaysUsed += Y`.
4. State transitions to `PAUSED`.

### 6.3 Early Resume & Unconsumed Quota Restoration
If an operator resumes a subscription early on day $D < \text{freezeEndDate}$:
1. The open `SubscriptionFreeze` record is marked with `actualResumeDate = today`.
2. Unconsumed days $U = \text{originalFreezeDays} - \text{effectiveFreezeDays}$ are calculated.
3. If $U > 0$, the subscription `endDate` is pulled back by $U$ days, and $U$ days are credited back to `freezeDaysUsed`.
4. Idempotency: Calling resume on an already `ACTIVE` subscription is a safe no-op.

---

## 7. Multi-Tenant Isolation & Security
- All plan catalog and subscription operations are strictly filtered by `TenantContext.getTenantId()`.
- Cross-tenant requests return `404 NOT_FOUND` to prevent identifier leakage.
- Granular permissions: `PLAN_VIEW`, `PLAN_CREATE`, `PLAN_UPDATE`, `PLAN_ARCHIVE`, `SUBSCRIPTION_VIEW`, `SUBSCRIPTION_CREATE`, `SUBSCRIPTION_PAUSE`, `SUBSCRIPTION_RESUME`, `SUBSCRIPTION_CANCEL`.
