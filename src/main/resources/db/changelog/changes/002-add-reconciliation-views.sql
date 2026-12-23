--liquibase formatted sql

--changeset lankaledger:002-reconciliation-view
CREATE OR REPLACE VIEW vw_account_audit_reconciliation AS
SELECT
    a.id AS account_id,
    a.account_number,
    a.balance AS current_balance,
    COALESCE(SUM(CASE WHEN l.entry_type = 'CREDIT' THEN l.amount ELSE -l.amount END), 0.0000) AS ledger_calculated_balance,
    (a.balance - COALESCE(SUM(CASE WHEN l.entry_type = 'CREDIT' THEN l.amount ELSE -l.amount END), 0.0000)) AS discrepancy
FROM accounts a
LEFT JOIN ledger_entries l ON a.id = l.account_id
GROUP BY a.id, a.account_number, a.balance;

--rollback DROP VIEW IF EXISTS vw_account_audit_reconciliation;
