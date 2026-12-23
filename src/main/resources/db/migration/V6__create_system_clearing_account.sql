-- Sprint 7: System/Clearing account for deposit/withdrawal double-entry bookkeeping
-- This account is used as the counterparty for deposit and withdrawal ledger entries
-- It MUST NOT be used for customer-facing operations directly

-- Use gen_random_uuid() instead of uuid-ossp.generate_uuid() for PostgreSQL compatibility
-- Enable UUID generation if not already available
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Drop NOT NULL constraint on user_id to allow system accounts with no owner
ALTER TABLE accounts ALTER COLUMN user_id DROP NOT NULL;

-- Create the system/clearing account with explicit SYSTEM account type and no user owner
-- This account serves as the DEBIT counterparty in deposit ledger entries
-- and CREDIT counterparty in withdrawal ledger entries
INSERT INTO accounts (id, user_id, account_number, iban, account_type, currency, balance, available_balance, status, created_at, updated_at)
SELECT gen_random_uuid(), NULL, 'CLR000000001', 'CLR000000000000000000000000', 'SYSTEM', 'TRY', 0.00, 0.00, 'ACTIVE', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM accounts WHERE account_number = 'CLR000000001');

-- Note: No user row is created for this account.
-- The system account is distinguished by account_type = 'SYSTEM' and user_id IS NULL.
-- Application code must ensure this account is never transferred to customers.