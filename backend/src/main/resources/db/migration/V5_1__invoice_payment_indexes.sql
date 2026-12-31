-- Matrixova Migration V5_1: Additional Indexes for Invoices & Payments

CREATE INDEX IF NOT EXISTS idx_invoices_org_sub ON invoices(organization_id, subscription_id);
CREATE INDEX IF NOT EXISTS idx_payments_org_status ON payments(organization_id, status);
CREATE INDEX IF NOT EXISTS idx_payments_customer ON payments(customer_id);
CREATE INDEX IF NOT EXISTS idx_payment_attempts_invoice ON payment_attempts(invoice_id);
