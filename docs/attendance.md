# Matrixova — Attendance & Real-Time QR Check-in Architecture

## 1. Overview
The Attendance domain (`com.matrixova.attendance`) provides tenant-isolated check-in/check-out lifecycle management, zero-trust opaque QR token verification, decoupled access rule evaluation, facility capacity enforcement, and real-time occupancy tracking.

## 2. Core Components

### 2.1 `Attendance` Aggregate (`attendances` table)
- Extends `TenantBaseEntity` for strict `organization_id` tenant scoping and audit columns (`created_at`, `updated_at`, `created_by`, `updated_by`, `version`).
- Tracks `branchId`, `customerId`, optional `subscriptionId`, `checkInTime`, `checkOutTime`, `method` (`QR_CODE`, `MANUAL_STAFF`, `NFC`, `BIOMETRIC`), `verifiedByUserId`, `status` (`APPROVED`, `REJECTED`, `OVER_CAPACITY`), and `rejectionReason`.
- Helper methods:
  - `isOpen()`: returns `true` when `status == APPROVED` and `checkOutTime == null`.
  - `checkout(Instant)`: sets `checkOutTime` (idempotent on already closed records).

### 2.2 Secure QR Verification & Tenant Isolation
- Check-in requests accept only `{ qrToken, branchId }`; no customer ID, PII, or client-submitted tenant ID is trusted.
- `AttendanceService.checkInWithQr(...)` derives `organizationId` exclusively from `SecurityUtils.getRequiredTenantId()`.
- `CustomerRepository.findByQrToken(qrToken)` resolves the member; if the token does not exist or belongs to a different organization, an `INVALID_QR_TOKEN` `REJECTED` audit record and `ACCESS_DENIED` event are logged.
- QR token rotation/revocation on the `Customer` domain immediately invalidates old tokens.

### 2.3 Rapid Scan Cooldown & Open Session Idempotency
- **15-second cooldown (`COOLDOWN_SECONDS = 15`)**: If a customer has an `APPROVED` scan within the last 15 seconds and an open check-in session, the existing open `AttendanceResponseDto` is returned without inserting a duplicate record.
- **Open session guard**: If a customer already has an open `APPROVED` session (`checkOutTime IS NULL`), subsequent check-in attempts return the active open session instead of creating overlapping open records.

### 2.4 `AccessRuleEvaluator`
Evaluates access in strict order for `today`:
1. **Customer Status**: Rejects `INACTIVE` (`CUSTOMER_INACTIVE`), `SUSPENDED` (`CUSTOMER_SUSPENDED`), or `ARCHIVED` (`CUSTOMER_ARCHIVED`).
2. **Branch Status**: Rejects missing (`BRANCH_NOT_FOUND`) or inactive (`BRANCH_INACTIVE`) branches.
3. **Subscription Validity**: Checks tenant-scoped subscriptions for the customer:
   - Requires status `ACTIVE` or `EXPIRING` where `startDate <= today <= endDate`.
   - Prioritizes specific denial reasons if no valid subscription exists: `SUBSCRIPTION_PAUSED`, `SUBSCRIPTION_NOT_STARTED`, `SUBSCRIPTION_EXPIRED`, or `NO_ACTIVE_SUBSCRIPTION`.
4. **Branch Capacity**: If `branch.capacity > 0`, counts active open `APPROVED` sessions at the branch; if `currentOccupancy >= capacity`, denies with `CAPACITY_EXCEEDED` and records status `OVER_CAPACITY`.

### 2.5 Occupancy & Domain Events
- `AttendanceService.getBranchOccupancy(branchId)` computes live `currentOccupancy`, `capacity`, `occupancyRatePercentage`, and `isCapacityExceeded`.
- `AttendanceEventPublisher` publishes Spring `AttendanceEvent` records (`CHECK_IN`, `CHECK_OUT`, `ACCESS_DENIED`, `CAPACITY_UPDATED`) ready for downstream WebSocket/SSE or notification listeners.

## 3. Database Migration (`V7__attendance_enhancements.sql`)
- Adds `capacity INT NOT NULL DEFAULT 0` to `branches`.
- Creates partial and composite indexes:
  - `idx_attendances_active_occupancy` on `(organization_id, branch_id, check_out_time, status) WHERE status = 'APPROVED' AND check_out_time IS NULL`
  - `idx_attendances_org_cust_recent` on `(organization_id, customer_id, check_in_time DESC)`
  - `idx_attendances_org_status_time` on `(organization_id, status, check_in_time DESC)`
