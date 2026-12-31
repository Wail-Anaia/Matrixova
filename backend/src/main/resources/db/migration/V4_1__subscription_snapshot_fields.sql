-- Matrixova Migration V4_1: Subscription Commercial Terms Snapshot & Numbering

ALTER TABLE subscriptions
ADD COLUMN IF NOT EXISTS subscription_number VARCHAR(50),
ADD COLUMN IF NOT EXISTS price NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
ADD COLUMN IF NOT EXISTS currency VARCHAR(3) NOT NULL DEFAULT 'USD',
ADD COLUMN IF NOT EXISTS billing_cycle VARCHAR(50) NOT NULL DEFAULT 'MONTHLY',
ADD COLUMN IF NOT EXISTS interval_count INT NOT NULL DEFAULT 1,
ADD COLUMN IF NOT EXISTS duration_days INT NOT NULL DEFAULT 30,
ADD COLUMN IF NOT EXISTS max_freezes_allowed INT NOT NULL DEFAULT 1,
ADD COLUMN IF NOT EXISTS max_freeze_days_total INT NOT NULL DEFAULT 30,
ADD COLUMN IF NOT EXISTS grace_period_days INT NOT NULL DEFAULT 3;

CREATE INDEX IF NOT EXISTS idx_subs_org_cust ON subscriptions(organization_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_subs_org_plan ON subscriptions(organization_id, plan_id);
CREATE INDEX IF NOT EXISTS idx_subs_org_number ON subscriptions(organization_id, subscription_number);
