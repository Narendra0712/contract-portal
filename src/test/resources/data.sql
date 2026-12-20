-- Test fixtures only (loaded by the "test" profile into H2); production data lives in MySQL.
INSERT INTO customers (account_no, name, email) VALUES ('DEMO000001', 'Sample Customer', 'sample.customer@example.com');

INSERT INTO contracts (id, account_no, doc_type, contract_date, contract_no, match_id) VALUES
 (1, 'DEMO000001', 'Contract Note', DATEADD('DAY', -2, CURRENT_DATE), 'CN-1001', 'M-5001'),
 (2, 'DEMO000001', 'Contract Note', DATEADD('DAY', -5, CURRENT_DATE), 'CN-1002', 'M-5002'),
 (3, 'DEMO000001', 'Contract Note', DATEADD('DAY', -9, CURRENT_DATE), 'CN-1003', 'M-5003'),
 (4, 'DEMO000001', 'Annual Global Transaction Statement', DATEADD('DAY', -20, CURRENT_DATE), 'CN-1004', 'M-5004');

UPDATE contracts SET exchange = 'OTHRDB';

INSERT INTO trades (contract_id, symbol, side, quantity, price)
SELECT c.id, t.symbol, t.side, t.base_qty + c.id * 10, t.price FROM contracts c
CROSS JOIN (SELECT 'DEMO-ALPHA' symbol, 'BUY' side, 100 base_qty, 250.50 price
            UNION ALL SELECT 'DEMO-BETA', 'SELL', 50, 1180.25
            UNION ALL SELECT 'DEMO-GAMMA', 'BUY', 200, 75.10) t;

INSERT INTO userdetails (login_id, password_hash, full_name, enabled) VALUES ('test', '$2b$10$C6VlBMOSesaBAlgBtkJTheReP4U8SyYF5JnEbC5zr3Z.iMUNT5T7W', 'Test User', TRUE);
INSERT INTO userdetails (login_id, password_hash, full_name, enabled) VALUES ('disabled', '$2b$10$C6VlBMOSesaBAlgBtkJTheReP4U8SyYF5JnEbC5zr3Z.iMUNT5T7W', 'Disabled Agent', FALSE);
INSERT INTO userdetails (account_no, date_of_birth, full_name, enabled) VALUES ('DEMO000001', '1990-06-15', 'Sample Customer', TRUE);

INSERT INTO customers (account_no, name, email) VALUES ('DEMO000002', 'No Password Customer', 'nopass@example.com');
INSERT INTO contracts (id, account_no, doc_type, contract_date, contract_no, match_id)
VALUES (5, 'DEMO000002', 'Contract Note', CURRENT_DATE, 'CN-2001', 'M-6001');
INSERT INTO trades (contract_id, symbol, side, quantity, price) VALUES (5, 'DEMO-ALPHA', 'BUY', 10, 100.00);
