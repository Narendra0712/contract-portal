-- Tables and columns the application reads (MySQL syntax; adapt types for other databases).
-- If your real tables have other names, change @Table / @Column in
-- src/main/java/com/example/portal/entity/{Customer,Contract,Trade}.java to match them.
-- The app only SELECTs from these tables. docker-compose.yml runs every file in db/init on first start.


CREATE TABLE customers (
    account_no VARCHAR(30)  NOT NULL PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    email      VARCHAR(255)
);

CREATE TABLE contracts (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_no    VARCHAR(30) NOT NULL,
    doc_type      VARCHAR(60) NOT NULL,   -- 'Contract Note' or 'Annual Global Transaction Statement'
    contract_date DATE        NOT NULL,
    contract_no   VARCHAR(30) NOT NULL,
    match_id      VARCHAR(30) NOT NULL,
    exchange      VARCHAR(20) NULL,       -- shown in the statement list, e.g. OTHRDB
    CONSTRAINT uk_contract_match UNIQUE (contract_no, match_id),
    INDEX idx_contract_search (account_no, doc_type, contract_date)
);

CREATE TABLE trades (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    contract_id BIGINT         NOT NULL,
    symbol      VARCHAR(40)    NOT NULL,
    side        VARCHAR(4)     NOT NULL,   -- BUY / SELL
    quantity    INT            NOT NULL,
    price       DECIMAL(18,2)  NOT NULL,
    FOREIGN KEY (contract_id) REFERENCES contracts(id)
);

-- Portal users and customer PDF passwords (one table, two kinds of row):
--   portal user : login_id + password_hash (BCrypt, e.g. from `htpasswd -nbBC 10 "" 'secret' | tr -d ':\n'`)
--   customer    : account_no + full_name + date_of_birth; the customer's PDFs open with the password
--                 first 4 letters of full_name (capitals) + date_of_birth as DDMMYY, e.g. SAMP150690
CREATE TABLE userdetails (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    login_id      VARCHAR(50)  NULL UNIQUE,
    password_hash VARCHAR(100) NULL,
    full_name     VARCHAR(100) NULL,
    account_no    VARCHAR(30)  NULL,
    date_of_birth DATE         NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    INDEX idx_userdetails_account (account_no)
);
