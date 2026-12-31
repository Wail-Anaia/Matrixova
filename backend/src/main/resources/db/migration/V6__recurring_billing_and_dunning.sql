-- Matrixova Migration V6: Automated Recurring Billing & Dunning Engine

-- 1. Idempotency support on invoices for recurring billing cycles
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS billing_period_start DATE;
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS billing_period_end DATE;

CREATE UNIQUE INDEX IF NOT EXISTS uk_invoices_sub_period 
    ON invoices (subscription_id, billing_period_start) 
    WHERE subscription_id IS NOT NULL AND status != 'VOID';

-- 2. Billing Runs Audit Table
CREATE TABLE IF NOT EXISTS billing_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    run_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    target_date DATE NOT NULL,
    subscriptions_processed INT NOT NULL DEFAULT 0,
    invoices_created INT NOT NULL DEFAULT 0,
    payments_collected INT NOT NULL DEFAULT 0,
    payments_failed INT NOT NULL DEFAULT 0,
    total_amount_collected NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    error_summary TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_billing_runs_org_date ON billing_runs(organization_id, target_date);
CREATE INDEX IF NOT EXISTS idx_billing_runs_status ON billing_runs(status);

-- 3. Dunning & Grace Period Tracking Cases
CREATE TABLE IF NOT EXISTS dunning_cases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    subscription_id UUID NOT NULL REFERENCES subscriptions(id) ON DELETE CASCADE,
    invoice_id UUID NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE RESTRICT,
    status VARCHAR(50) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 3,
    next_retry_at TIMESTAMPTZ,
    last_attempt_at TIMESTAMPTZ,
    last_error_message TEXT,
    grace_period_end_date DATE,
    resolved_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_dunning_cases_invoice UNIQUE (invoice_id)
);

CREATE INDEX IF NOT EXISTS idx_dunning_cases_org_status ON dunning_cases(organization_id, status);
CREATE INDEX IF NOT EXISTS idx_dunning_cases_retry ON dunning_cases(status, next_retry_at);
CREATE INDEX IF NOT EXISTS idx_dunning_cases_sub ON dunning_cases(subscription_id);

