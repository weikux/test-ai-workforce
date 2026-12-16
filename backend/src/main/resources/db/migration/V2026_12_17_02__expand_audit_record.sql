--liquibase formatted sql

--changeset ai4se:006-expand-audit-record
ALTER TABLE audit.audit_record ADD COLUMN action VARCHAR(64);
ALTER TABLE audit.audit_record ADD COLUMN object_type VARCHAR(64);
ALTER TABLE audit.audit_record ADD COLUMN object_id VARCHAR(255);
ALTER TABLE audit.audit_record ADD COLUMN object_label VARCHAR(255);

UPDATE audit.audit_record
SET action = CASE action_code
        WHEN 'CREATE_VOUCHER' THEN 'voucher_create'
        WHEN 'POST_VOUCHER' THEN 'voucher_post'
        WHEN 'CLOSE' THEN 'period_close'
        WHEN 'COMPANY' THEN 'company_update'
        WHEN 'CREATE_ACCOUNT' THEN 'account_create'
        WHEN 'CHANGE_ROLE' THEN 'role_change'
        WHEN 'ENABLE' THEN 'account_enable'
        WHEN 'DISABLE' THEN 'account_disable'
        WHEN 'RESET' THEN 'password_reset'
        ELSE action_code END,
    object_type = CASE action_code
        WHEN 'CREATE_VOUCHER' THEN 'voucher'
        WHEN 'POST_VOUCHER' THEN 'voucher'
        WHEN 'CLOSE' THEN 'accounting_period'
        WHEN 'COMPANY' THEN 'company'
        ELSE 'account' END,
    object_id = object_ref,
    object_label = object_ref;

--rollback ALTER TABLE audit.audit_record DROP COLUMN object_label;
--rollback ALTER TABLE audit.audit_record DROP COLUMN object_id;
--rollback ALTER TABLE audit.audit_record DROP COLUMN object_type;
--rollback ALTER TABLE audit.audit_record DROP COLUMN action;

--changeset ai4se:007-audit-timestamp-mysql dbms:mysql
ALTER TABLE audit.audit_record MODIFY occurred_at TIMESTAMP(6) NOT NULL;
--rollback SELECT 1;

--changeset ai4se:008-audit-timestamp-h2 dbms:h2
ALTER TABLE audit.audit_record ALTER COLUMN occurred_at TIMESTAMP(6) NOT NULL;
--rollback SELECT 1;
