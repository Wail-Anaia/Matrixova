-- Matrixova Migration V3_1: Organization Sequences for Concurrent Customer/Invoice Numbering

CREATE TABLE organization_sequences (
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    sequence_type VARCHAR(50) NOT NULL,
    current_value BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (organization_id, sequence_type)
);

CREATE INDEX idx_org_sequences_org_type ON organization_sequences(organization_id, sequence_type);

CREATE INDEX IF NOT EXISTS idx_customers_org_email ON customers(organization_id, email);
CREATE INDEX IF NOT EXISTS idx_customers_org_phone ON customers(organization_id, phone);
CREATE INDEX IF NOT EXISTS idx_customers_org_branch ON customers(organization_id, branch_id);
