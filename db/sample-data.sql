-- OPTIONAL: a few rows to try the app against an empty database. Not loaded automatically.
--   mysql -u portal -pportal contractportal < db/sample-data.sql
-- Skip this file when you use your own data; the PDF is filled from whatever is in these tables.
INSERT INTO customers (account_no, name, email) VALUES ('DEMO000001', 'Sample Customer', 'sample.customer@example.com');
INSERT INTO contracts (account_no, doc_type, contract_date, contract_no, match_id, exchange)
VALUES ('DEMO000001', 'Contract Note', CURDATE(), 'CN-1001', 'M-5001', 'OTHRDB');
INSERT INTO trades (contract_id, symbol, side, quantity, price)
VALUES (LAST_INSERT_ID(), 'SAMPLE-A', 'BUY', 100, 250.50), (LAST_INSERT_ID(), 'SAMPLE-B', 'SELL', 50, 1180.25);

-- Sample portal user: login "test", password "test123" (BCrypt). Change or delete it before real use.
INSERT INTO userdetails (login_id, password_hash, full_name, enabled)
VALUES ('test', '$2b$10$C6VlBMOSesaBAlgBtkJTheReP4U8SyYF5JnEbC5zr3Z.iMUNT5T7W', 'Test User', TRUE);
-- Customer details for DEMO000001: its PDFs open with SAMP150690 (SAMP = first 4 letters of the name, 150690 = 15/06/1990)
INSERT INTO userdetails (account_no, date_of_birth, full_name, enabled)
VALUES ('DEMO000001', '1990-06-15', 'Sample Customer', TRUE);
