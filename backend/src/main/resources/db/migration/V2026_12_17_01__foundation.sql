--liquibase formatted sql

--changeset ai4se:002-role-reset
ALTER TABLE user_account ADD COLUMN role_code VARCHAR(24) DEFAULT 'ACCOUNTANT' NOT NULL;
UPDATE user_account SET role_code = 'ADMIN' WHERE is_system_admin = TRUE;
ALTER TABLE user_account ADD CONSTRAINT ck_role CHECK (role_code IN ('ADMIN','ACCOUNTANT','CHIEF_ACCOUNTANT','CFO'));
CREATE TABLE password_setup (
    account_id VARCHAR(32) PRIMARY KEY,
    token_hash CHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL
);
--rollback DROP TABLE password_setup; ALTER TABLE user_account DROP CONSTRAINT ck_role; ALTER TABLE user_account DROP COLUMN role_code;

--changeset ai4se:003-company
CREATE TABLE company_profile (
    id INT PRIMARY KEY,
    company_name VARCHAR(255),
    tax_code VARCHAR(14),
    address VARCHAR(1000),
    logo LONGTEXT,
    fiscal_month INT,
    CONSTRAINT single_company CHECK (id = 1)
);
INSERT INTO company_profile(id) VALUES (1);
CREATE TABLE fiscal_year (
    start_year INT PRIMARY KEY,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL
);
CREATE TABLE accounting_period (
    id INT PRIMARY KEY,
    start_year INT NOT NULL REFERENCES fiscal_year(start_year),
    start_date DATE NOT NULL UNIQUE,
    end_date DATE NOT NULL UNIQUE,
    period_status VARCHAR(6) NOT NULL CHECK (period_status IN ('Open', 'Closed')),
    closed_by VARCHAR(32),
    closed_at TIMESTAMP(3) NULL,
    hash_digest CHAR(64)
);
--rollback DROP TABLE accounting_period; DROP TABLE fiscal_year; DROP TABLE company_profile;

--changeset ai4se:004-vouchers
CREATE TABLE voucher (
    voucher_no VARCHAR(50) PRIMARY KEY,
    voucher_date DATE NOT NULL,
    period_id INT NOT NULL REFERENCES accounting_period(id),
    description VARCHAR(1000) NOT NULL,
    voucher_status VARCHAR(6) NOT NULL CHECK (voucher_status IN ('Draft','Posted')),
    created_by VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL,
    posted_by VARCHAR(32),
    posted_at TIMESTAMP(3) NULL
);
CREATE INDEX idx_voucher_period ON voucher(period_id);
CREATE TABLE voucher_line (
    voucher_no VARCHAR(50) NOT NULL REFERENCES voucher(voucher_no),
    line_number INT NOT NULL,
    account_code VARCHAR(64) NOT NULL,
    side VARCHAR(6) NOT NULL CHECK (side IN ('DEBIT','CREDIT')),
    amount DECIMAL(30,0) NOT NULL CHECK (amount > 0),
    PRIMARY KEY(voucher_no, line_number)
);
CREATE TABLE ledger_entry (
    voucher_no VARCHAR(50) NOT NULL,
    line_number INT NOT NULL,
    voucher_date DATE NOT NULL,
    period_id INT NOT NULL,
    account_code VARCHAR(64) NOT NULL,
    side VARCHAR(6) NOT NULL,
    amount DECIMAL(30,0) NOT NULL,
    PRIMARY KEY(voucher_no, line_number),
    FOREIGN KEY(voucher_no,line_number) REFERENCES voucher_line(voucher_no,line_number)
);
--rollback DROP TABLE ledger_entry; DROP TABLE voucher_line; DROP TABLE voucher;

--changeset ai4se:005-audit
CREATE SCHEMA IF NOT EXISTS audit;
CREATE TABLE audit.audit_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    operator_account_id VARCHAR(32) NOT NULL,
    operator_name VARCHAR(100) NOT NULL,
    occurred_at TIMESTAMP(3) NOT NULL,
    action_code VARCHAR(50) NOT NULL,
    object_ref VARCHAR(255) NOT NULL
);
CREATE INDEX idx_audit_order ON audit.audit_record(occurred_at, id);
--rollback DROP TABLE audit.audit_record;
