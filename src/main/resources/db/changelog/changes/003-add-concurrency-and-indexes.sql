--liquibase formatted sql

--changeset lankaledger:003-add-version
ALTER TABLE accounts ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
--rollback ALTER TABLE accounts DROP COLUMN IF EXISTS version;

--changeset lankaledger:004-add-tx-indexes
CREATE INDEX idx_transactions_source_account ON transactions(source_account_id);
CREATE INDEX idx_transactions_destination_account ON transactions(destination_account_id);
--rollback DROP INDEX IF EXISTS idx_transactions_destination_account;
--rollback DROP INDEX IF EXISTS idx_transactions_source_account;

--changeset lankaledger:005-add-tx-status-index
CREATE INDEX idx_transactions_status_created ON transactions(status, created_at);
--rollback DROP INDEX IF EXISTS idx_transactions_status_created;

--changeset lankaledger:006-add-ledger-tx-account-index
CREATE INDEX idx_ledger_transaction_account ON ledger_entries(transaction_id, account_id);
--rollback DROP INDEX IF EXISTS idx_ledger_transaction_account;