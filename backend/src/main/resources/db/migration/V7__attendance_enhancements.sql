-- Matrixova Migration V7: Attendance Enhancements & Branch Capacity

-- 1. Add capacity column to branches
ALTER TABLE branches ADD COLUMN IF NOT EXISTS capacity INT NOT NULL DEFAULT 0;

-- 2. Performance indexes for active occupancy and recent attendance lookups
CREATE INDEX IF NOT EXISTS idx_attendances_active_occupancy 
ON attendances (organization_id, branch_id, check_out_time, status) 
WHERE status = 'APPROVED' AND check_out_time IS NULL;

CREATE INDEX IF NOT EXISTS idx_attendances_org_cust_recent 
ON attendances (organization_id, customer_id, check_in_time DESC);

CREATE INDEX IF NOT EXISTS idx_attendances_org_status_time 
ON attendances (organization_id, status, check_in_time DESC);
