# Matrixova — Database Architecture & Schema Specification

## 1. Relational Architecture Principles
- **Identifier Strategy**: `UUIDv4` primary keys for all public/business entities (`id UUID PRIMARY KEY DEFAULT gen_random_uuid()`).
- **Audit Columns**: Every tenant-owned table inherits standard audit metadata:
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `created_by UUID` (references `users.id`)
  - `updated_by UUID` (references `users.id`)
  - `version BIGINT NOT NULL DEFAULT 0` (Optimistic locking for financial/subscription mutations)
- **Multi-Tenant Indexing**: Every tenant table has a composite index on `(organization_id, ...)` to ensure optimal query plans under tenant filtering.

---

## 2. Complete Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    USERS ||--o{ ORGANIZATION_MEMBERSHIPS : holds
    ORGANIZATIONS ||--o{ ORGANIZATION_MEMBERSHIPS : includes
    ORGANIZATIONS ||--o{ BRANCHES : owns
    ORGANIZATION_MEMBERSHIPS ||--o{ MEMBERSHIP_ROLES : has
    ROLES ||--o{ MEMBERSHIP_ROLES : assigned_to
    ROLES ||--o{ ROLE_PERMISSIONS : contains
    PERMISSIONS ||--o{ ROLE_PERMISSIONS : mapped_in

    ORGANIZATIONS ||--o{ CUSTOMERS : manages
    BRANCHES ||--o{ CUSTOMERS : registers
    CUSTOMERS ||--o{ CUSTOMER_ADDRESSES : has
    CUSTOMERS ||--o{ CUSTOMER_CONTACTS : has

    ORGANIZATIONS ||--o{ PLANS : offers
    PLANS ||--o{ PLAN_FEATURES : includes

    CUSTOMERS ||--o{ SUBSCRIPTIONS : subscribes_to
    PLANS ||--o{ SUBSCRIPTIONS : defines
    SUBSCRIPTIONS ||--o{ SUBSCRIPTION_HISTORY : tracks
    SUBSCRIPTIONS ||--o{ SUBSCRIPTION_FREEZES : has

    CUSTOMERS ||--o{ INVOICES : billed_to
    SUBSCRIPTIONS ||--o{ INVOICES : generates
    INVOICES ||--o{ INVOICE_ITEMS : contains
    INVOICES ||--o{ PAYMENTS : settles
    PAYMENTS ||--o{ PAYMENT_ATTEMPTS : records

    CUSTOMERS ||--o{ ATTENDANCES : checks_in
    BRANCHES ||--o{ ATTENDANCES : hosts

    ORGANIZATIONS ||--o{ NOTIFICATION_TEMPLATES : customizes
    CUSTOMERS ||--o{ NOTIFICATIONS : receives
    ORGANIZATIONS ||--o{ AUDIT_LOGS : records

    SAAS_PLANS ||--o{ ORGANIZATION_SAAS_SUBSCRIPTIONS : dictates
    ORGANIZATIONS ||--o{ ORGANIZATION_SAAS_SUBSCRIPTIONS : pays
```

---

## 3. Database Table Definitions & Data Dictionary

### 3.1 Identity, Organizations & Multi-Tenancy

#### `users`
- **Purpose**: Global user identity across the SaaS platform.
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `email VARCHAR(255) NOT NULL UNIQUE`
  - `password_hash VARCHAR(255) NOT NULL`
  - `first_name VARCHAR(100) NOT NULL`
  - `last_name VARCHAR(100) NOT NULL`
  - `phone VARCHAR(50)`
  - `avatar_url VARCHAR(512)`
  - `is_active BOOLEAN NOT NULL DEFAULT TRUE`
  - `email_verified BOOLEAN NOT NULL DEFAULT FALSE`
  - `mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE`
  - `mfa_secret VARCHAR(255)`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Indexes**: `idx_users_email (email)`

#### `organizations`
- **Purpose**: Independent tenant entity.
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `name VARCHAR(255) NOT NULL`
  - `slug VARCHAR(100) NOT NULL UNIQUE`
  - `legal_name VARCHAR(255)`
  - `tax_id VARCHAR(100)`
  - `currency VARCHAR(3) NOT NULL DEFAULT 'USD'`
  - `timezone VARCHAR(100) NOT NULL DEFAULT 'UTC'`
  - `locale VARCHAR(10) NOT NULL DEFAULT 'en'`
  - `logo_url VARCHAR(512)`
  - `status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE'` -- ACTIVE, SUSPENDED, TRIAL, CANCELLED
  - `settings_json JSONB DEFAULT '{}'::jsonb`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Indexes**: `idx_organizations_slug (slug)`, `idx_organizations_status (status)`

#### `organization_memberships`
- **Purpose**: Decoupled M:N relation between users and organizations, enabling multi-tenant user access.
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `branch_id UUID REFERENCES branches(id) ON DELETE SET NULL`
  - `is_owner BOOLEAN NOT NULL DEFAULT FALSE`
  - `status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE'` -- ACTIVE, INVITED, SUSPENDED
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Constraints**: `UNIQUE (user_id, organization_id)`
- **Indexes**: `idx_org_memberships_user (user_id)`, `idx_org_memberships_org (organization_id)`

#### `branches`
- **Purpose**: Physical locations / facilities within an organization.
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `name VARCHAR(255) NOT NULL`
  - `code VARCHAR(50) NOT NULL`
  - `address_line1 VARCHAR(255)`
  - `city VARCHAR(100)`
  - `state VARCHAR(100)`
  - `postal_code VARCHAR(20)`
  - `country VARCHAR(100)`
  - `phone VARCHAR(50)`
  - `email VARCHAR(255)`
  - `capacity INT NOT NULL DEFAULT 0`
  - `is_active BOOLEAN NOT NULL DEFAULT TRUE`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Constraints**: `UNIQUE (organization_id, code)`
- **Indexes**: `idx_branches_org (organization_id)`

---

### 3.2 RBAC & Permissions

#### `roles`
- **Columns**: `id UUID PRIMARY KEY`, `organization_id UUID REFERENCES organizations(id)`, `name VARCHAR(100) NOT NULL`, `code VARCHAR(100) NOT NULL`, `description TEXT`, `is_system BOOLEAN DEFAULT FALSE`
- **Constraints**: `UNIQUE (organization_id, code)`

#### `permissions`
- **Columns**: `id UUID PRIMARY KEY`, `code VARCHAR(100) NOT NULL UNIQUE`, `module VARCHAR(50) NOT NULL`, `description TEXT`

#### `role_permissions`
- **Columns**: `role_id UUID REFERENCES roles(id) ON DELETE CASCADE`, `permission_id UUID REFERENCES permissions(id) ON DELETE CASCADE`, `PRIMARY KEY (role_id, permission_id)`

#### `membership_roles`
- **Columns**: `membership_id UUID REFERENCES organization_memberships(id) ON DELETE CASCADE`, `role_id UUID REFERENCES roles(id) ON DELETE CASCADE`, `PRIMARY KEY (membership_id, role_id)`

---

### 3.3 Customers & CRM

#### `customers`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `branch_id UUID REFERENCES branches(id) ON DELETE SET NULL`
  - `customer_number VARCHAR(50) NOT NULL`
  - `first_name VARCHAR(100) NOT NULL`
  - `last_name VARCHAR(100) NOT NULL`
  - `email VARCHAR(255)`
  - `phone VARCHAR(50)`
  - `gender VARCHAR(20)`
  - `date_of_birth DATE`
  - `photo_url VARCHAR(512)`
  - `qr_token VARCHAR(255) NOT NULL UNIQUE`
  - `status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE'` -- ACTIVE, INACTIVE, BLOCKED, LEAD
  - `emergency_contact_name VARCHAR(150)`
  - `emergency_contact_phone VARCHAR(50)`
  - `notes TEXT`
  - `custom_attributes JSONB DEFAULT '{}'::jsonb`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `created_by UUID REFERENCES users(id)`
  - `updated_by UUID REFERENCES users(id)`
- **Constraints**: `UNIQUE (organization_id, customer_number)`
- **Indexes**: `idx_customers_org_status (organization_id, status)`, `idx_customers_qr (qr_token)`, `idx_customers_search (organization_id, last_name, first_name)`

---

### 3.4 Plans & Subscriptions

#### `plans`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `name VARCHAR(255) NOT NULL`
  - `code VARCHAR(50) NOT NULL`
  - `description TEXT`
  - `billing_cycle VARCHAR(50) NOT NULL` -- MONTHLY, QUARTERLY, SEMIANNUAL, ANNUAL, CUSTOM
  - `interval_count INT NOT NULL DEFAULT 1`
  - `duration_days INT NOT NULL`
  - `price NUMERIC(12, 2) NOT NULL`
  - `currency VARCHAR(3) NOT NULL`
  - `grace_period_days INT NOT NULL DEFAULT 3`
  - `max_freezes_allowed INT NOT NULL DEFAULT 1`
  - `max_freeze_days_total INT NOT NULL DEFAULT 30`
  - `is_active BOOLEAN NOT NULL DEFAULT TRUE`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Constraints**: `UNIQUE (organization_id, code)`
- **Indexes**: `idx_plans_org (organization_id, is_active)`

#### `subscriptions`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE RESTRICT`
  - `plan_id UUID NOT NULL REFERENCES plans(id) ON DELETE RESTRICT`
  - `status VARCHAR(50) NOT NULL` -- PENDING, ACTIVE, PAUSED, EXPIRING, EXPIRED, CANCELLED
  - `start_date DATE NOT NULL`
  - `end_date DATE NOT NULL`
  - `next_billing_date DATE`
  - `auto_renew BOOLEAN NOT NULL DEFAULT FALSE`
  - `grace_period_end_date DATE`
  - `paused_at TIMESTAMPTZ`
  - `pause_resume_date DATE`
  - `cancelled_at TIMESTAMPTZ`
  - `cancellation_reason TEXT`
  - `freeze_count_used INT NOT NULL DEFAULT 0`
  - `freeze_days_used INT NOT NULL DEFAULT 0`
  - `version BIGINT NOT NULL DEFAULT 0`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Indexes**:
  - `idx_subs_org_status (organization_id, status)`
  - `idx_subs_cust (customer_id)`
  - `idx_subs_renew_scan (status, auto_renew, next_billing_date)`
  - `idx_subs_expire_scan (status, end_date)`

#### `subscription_freezes`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `subscription_id UUID NOT NULL REFERENCES subscriptions(id) ON DELETE CASCADE`
  - `freeze_start_date DATE NOT NULL`
  - `freeze_end_date DATE NOT NULL`
  - `actual_resume_date DATE`
  - `reason TEXT`
  - `approved_by UUID REFERENCES users(id)`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`

#### `subscription_history`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `subscription_id UUID NOT NULL REFERENCES subscriptions(id) ON DELETE CASCADE`
  - `from_status VARCHAR(50) NOT NULL`
  - `to_status VARCHAR(50) NOT NULL`
  - `reason TEXT`
  - `changed_by UUID REFERENCES users(id)`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`

---

### 3.5 Billing, Invoices & Payments

#### `invoices`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE RESTRICT`
  - `subscription_id UUID REFERENCES subscriptions(id) ON DELETE SET NULL`
  - `invoice_number VARCHAR(100) NOT NULL`
  - `status VARCHAR(50) NOT NULL` -- DRAFT, ISSUED, PAID, PARTIALLY_PAID, VOID, OVERDUE
  - `subtotal NUMERIC(12, 2) NOT NULL`
  - `tax_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00`
  - `discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00`
  - `total_amount NUMERIC(12, 2) NOT NULL`
  - `paid_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00`
  - `currency VARCHAR(3) NOT NULL`
  - `issue_date DATE NOT NULL`
  - `due_date DATE NOT NULL`
  - `billing_period_start DATE`
  - `billing_period_end DATE`
  - `paid_at TIMESTAMPTZ`
  - `pdf_storage_key VARCHAR(512)`
  - `notes TEXT`
  - `version BIGINT NOT NULL DEFAULT 0`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Constraints**: 
  - `UNIQUE (organization_id, invoice_number)`
  - `UNIQUE (subscription_id, billing_period_start)` WHERE `subscription_id IS NOT NULL AND status != 'VOID'`
- **Indexes**: `idx_invoices_org_status (organization_id, status)`, `idx_invoices_cust (customer_id)`, `idx_invoices_sub_period (subscription_id, billing_period_start)`

#### `payments`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE RESTRICT`
  - `customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE RESTRICT`
  - `payment_number VARCHAR(100) NOT NULL`
  - `amount NUMERIC(12, 2) NOT NULL`
  - `currency VARCHAR(3) NOT NULL`
  - `payment_method VARCHAR(50) NOT NULL` -- CASH, BANK_TRANSFER, CARD_TERMINAL, STRIPE, ONLINE_GATEWAY
  - `status VARCHAR(50) NOT NULL` -- PENDING, COMPLETED, FAILED, REFUNDED, PARTIALLY_REFUNDED
  - `paid_at TIMESTAMPTZ`
  - `receipt_url VARCHAR(512)`
  - `notes TEXT`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Constraints**: `UNIQUE (organization_id, payment_number)`
- **Indexes**: `idx_payments_invoice (invoice_id)`, `idx_payments_org (organization_id, paid_at)`

#### `payment_attempts`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `payment_id UUID REFERENCES payments(id) ON DELETE CASCADE`
  - `invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE`
  - `idempotency_key VARCHAR(255) NOT NULL UNIQUE`
  - `gateway_name VARCHAR(50) NOT NULL`
  - `gateway_transaction_id VARCHAR(255)`
  - `amount NUMERIC(12, 2) NOT NULL`
  - `currency VARCHAR(3) NOT NULL`
  - `status VARCHAR(50) NOT NULL` -- INITIATED, SUCCESS, FAILED, TIMEOUT
  - `error_code VARCHAR(100)`
  - `error_message TEXT`
  - `raw_gateway_response JSONB`
  - `attempted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Indexes**: `idx_payment_attempts_idem (idempotency_key)`

#### `billing_runs`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `run_type VARCHAR(50) NOT NULL` -- AUTOMATIC, MANUAL
  - `status VARCHAR(50) NOT NULL` -- RUNNING, COMPLETED, FAILED, PARTIAL_SUCCESS
  - `target_date DATE NOT NULL`
  - `subscriptions_evaluated INT NOT NULL DEFAULT 0`
  - `invoices_generated INT NOT NULL DEFAULT 0`
  - `payments_collected INT NOT NULL DEFAULT 0`
  - `failures_count INT NOT NULL DEFAULT 0`
  - `total_billed_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00`
  - `total_collected_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00`
  - `error_summary TEXT`
  - `started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `completed_at TIMESTAMPTZ`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Indexes**: `idx_billing_runs_org_date (organization_id, target_date)`

#### `dunning_cases`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE`
  - `subscription_id UUID REFERENCES subscriptions(id) ON DELETE SET NULL`
  - `customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE`
  - `status VARCHAR(50) NOT NULL` -- OPEN, RETRYING, IN_GRACE_PERIOD, EXHAUSTED, RESOLVED
  - `attempt_count INT NOT NULL DEFAULT 0`
  - `max_attempts INT NOT NULL DEFAULT 3`
  - `last_attempt_at TIMESTAMPTZ`
  - `next_retry_at TIMESTAMPTZ`
  - `grace_period_end_date DATE`
  - `last_error_message TEXT`
  - `resolved_at TIMESTAMPTZ`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Constraints**: `UNIQUE (organization_id, invoice_id)`
- **Indexes**: `idx_dunning_org_status (organization_id, status)`, `idx_dunning_next_retry (status, next_retry_at)`

---

### 3.6 Attendance & Gym Operations

#### `attendances`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE`
  - `branch_id UUID NOT NULL REFERENCES branches(id) ON DELETE RESTRICT`
  - `customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE RESTRICT`
  - `subscription_id UUID REFERENCES subscriptions(id) ON DELETE SET NULL`
  - `check_in_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
  - `check_out_time TIMESTAMPTZ`
  - `method VARCHAR(50) NOT NULL` -- QR_CODE, MANUAL_STAFF, NFC, BIOMETRIC
  - `verified_by_user_id UUID REFERENCES users(id)`
  - `status VARCHAR(50) NOT NULL DEFAULT 'APPROVED'` -- APPROVED, REJECTED, OVER_CAPACITY
  - `rejection_reason TEXT`
- **Indexes**:
  - `idx_attendances_org_time (organization_id, check_in_time)`
  - `idx_attendances_cust_time (customer_id, check_in_time)`
  - `idx_attendances_active_occupancy (organization_id, branch_id, check_out_time, status) WHERE status = 'APPROVED' AND check_out_time IS NULL`
  - `idx_attendances_org_cust_recent (organization_id, customer_id, check_in_time DESC)`
  - `idx_attendances_org_status_time (organization_id, status, check_in_time DESC)`

---

### 3.7 Audit Trail & Platform SaaS

#### `audit_logs`
- **Columns**:
  - `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`
  - `organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE`
  - `user_id UUID REFERENCES users(id) ON DELETE SET NULL`
  - `action VARCHAR(100) NOT NULL`
  - `entity_name VARCHAR(100) NOT NULL`
  - `entity_id UUID NOT NULL`
  - `old_value JSONB`
  - `new_value JSONB`
  - `ip_address VARCHAR(45)`
  - `user_agent VARCHAR(512)`
  - `created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP`
- **Indexes**: `idx_audit_org_entity (organization_id, entity_name, entity_id)`, `idx_audit_created (created_at)`

#### `saas_plans` & `organization_saas_subscriptions`
- **Purpose**: Matrixova's platform billing for customer organizations (FREE, STARTER, PRO, ENTERPRISE).
- Completely separated from organization customer plans.
