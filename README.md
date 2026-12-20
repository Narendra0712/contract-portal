# contract-portal

Spring Boot 3.5 + Thymeleaf demo of a call-center contract-note portal:
landing -> login -> contract search form -> result list (download / send mail) -> OTP logs.

## Run

Java 25 (LTS), Spring Boot 3.5.16, JasperReports 7.0.6, MySQL 8+, Maven.

1. Start MySQL. Either use your own server (create the tables from `db/init/01-schema.sql`, or map the entities to your
   existing tables) or run the bundled one: `docker compose up -d` (also starts MailHog for e-mail).
2. Point the app at it (defaults match docker-compose):

        export DB_URL='jdbc:mysql://dbhost:3306/trading?serverTimezone=Asia/Kolkata'
        export DB_USER=...  DB_PASSWORD=...
        export JWT_SECRET='at-least-32-random-characters-long......'   # optional; random per run if unset
        mvn spring-boot:run

3. Open http://localhost:8080/Call_Center/ and sign in with a user from the `userdetails` table (sample: `test` / `test123` from `db/sample-data.sql`), any listed domain.

Nothing is seeded: customers, contracts and trade lines come from your MySQL rows, found by contract number + match id.
The app only reads them (read-only connection, `ddl-auto=validate`, so it fails at startup if the tables do not
match the entities). To try it on an empty database, load `db/sample-data.sql` (optional). If your tables or columns are
named differently, edit `@Table`/`@Column` in `entity/Customer|Contract|Trade.java`.

`mvn test` needs no MySQL: tests run on in-memory H2 (MySQL mode) with fixtures in `src/test/resources/data.sql`.

## Sign-in (JWT, real users)

Users live in the `userdetails` table (`db/init/01-schema.sql`): `login_id` + BCrypt `password_hash` + `enabled`. The login page checks
the id, the password and that the domain is one of `portal.domains`; a wrong id costs the same time as a wrong password.
On success the server sets an HttpOnly, SameSite=Lax cookie `portal_token` holding an HS256 JWT (valid `portal.jwt.expiry-minutes`,
default 60). Set `JWT_SECRET` (32+ characters; Windows: `set JWT_SECRET=...`) so logins survive restarts - without it a random secret is generated on every start; set `JWT_COOKIE_SECURE=true` behind HTTPS.
API clients can get a token with `POST /api/auth/token {"loginId":"..","password":"..","domain":"DOMAIN1"}` and send
`Authorization: Bearer <token>` on any `/Call_Center/...` URL, for example the PDF link.
Create a user: `INSERT INTO userdetails (login_id, password_hash, full_name) VALUES ('agent1', '<bcrypt hash>', 'Agent One');`
(hash example: `htpasswd -nbBC 10 "" 'secret' | tr -d ':\n'`). `db/sample-data.sql` creates `test` / `test123` - remove it for real use.

## Password-protected PDFs

Every PDF (download, preview and e-mail attachment) is AES-encrypted. The open-password is built from the customer's
`userdetails` row (matched by `account_no`): **first four letters of the name + date of birth as DDMMYY**, upper case by default
(`portal.pdf.password-case=upper|lower|keep`). Example: "Sample Customer", born 15/06/1990 -> `SAMP150690`.
If the name or date of birth is missing the PDF is **not** created (HTTP 409 / no e-mail) instead of being sent unprotected.
The e-mail tells the customer how the password is formed, never the password itself.

## HTML templates with dynamic variables

- PDF layout: `src/main/resources/templates/pdf/contract-note.html` (Thymeleaf + OpenHTMLtoPDF; keep it well-formed XHTML).
  Variables: `d.brandName`, `d.statementDate`, `d.matchId`, `d.contractNo`, `d.accountNo`, `d.customerName`, `d.generatedOn`,
  `d.trades` (symbol, side, quantity, price, amount), `d.total`.
- E-mail body: `templates/mail/contract-mail.html` (customer name, contract numbers, dates).
- `portal.pdf.engine=html` (default) uses the HTML template; `portal.pdf.engine=jasper` (env `PDF_ENGINE`) uses the
  JasperReports 7.0.6 template described below. Both produce the same encrypted output.

## Statement list

`/Call_Center/ViewStatement.do?accountNo=...` ("Statement list" in the menu) shows every statement of an account as
Invoice Date, Invoice No. (contract number), Exchange (`contracts.exchange`) and a Download link to the protected PDF.
The date format follows `portal.statement-date-format` (default `MM/dd/yyyy`, as in the reference screenshot). The default theme is `banner` (see Themes).

## Pages

| URL | Page |
|---|---|
| `/Call_Center/` | Landing with Login button |
| `/Call_Center/Welcome.do` | User login |
| `/Call_Center/login.do` | Contract note search form (after login) |
| `/Call_Center/contractnote.do` | Result list (POST) |
| `/Call_Center/ViewStatement.do` | Statement On Demand list |
| `/Call_Center/otplogs.do` | Login OTP logs |

## PDF generation (JasperReports 7.0.6)

JasperReports 7 is modular, so `pom.xml` lists `jasperreports`, `jasperreports-pdf` (PDF export),
`jasperreports-jdt` (JRXML compiler) and `jasperreports-fonts` (DejaVu fonts embedded in the PDF).
The JRXML uses the **JasperReports 7 format** (`<element kind="textField" ...>`); JR 6 templates must be
converted (Jaspersoft Studio 7 does this). 

> JRXML expressions are compiled by ECJ. `pom.xml` pins ECJ 3.43.0 so it can read Java 25 class files; if you see
> "Unsupported class file major version" at startup, raise `ecj.version`. Run `mvn dependency:tree` after the first build.

Template: `src/main/resources/reports/contract_note.jrxml` (compiled once at startup by `ReportService`).

Parameters sent from the front end and passed into the report:

| Param (query / form field) | Report parameter | Notes |
|---|---|---|
| `statementDate` (dd/MM/yyyy) | `STATEMENT_DATE` | printed on the PDF |
| `matchId` | `MATCH_ID` | letters/digits/`-`/`_`, max 30 |
| `contractNo` | `CONTRACT_NO` | letters/digits/`-`/`_`, max 30 |

`matchId` + `contractNo` select the contract row in the database. The customer (`customers`) and the
trade lines (`trades`) of that contract are loaded from the database and fill the PDF header and table.

Ways to get a PDF:

- Form: `/Call_Center/statement.do` (inline preview + download button)
- Direct URL (login required):
  `/Call_Center/report/contract-note.pdf?statementDate=13/12/2026&matchId=M-5001&contractNo=CN-1001`
  add `&disposition=attachment` to force download
- "Download" links on the contract list page use the same endpoint

Demo pairs: M-5001/CN-1001, M-5002/CN-1002, M-5003/CN-1003, M-5004/CN-1004.

To change the layout, edit the JRXML (Jaspersoft Studio opens it directly). To add a parameter:
declare `<parameter>` in the JRXML, add it to `StatementRequest`, and put it in the `params` map in `ReportService`.

## E-mail

The **Send Mail** button on the contract list e-mails the ticked documents as PDF attachments
(`MailService`). The recipient is the address stored for the customer in the `customers` table - it is
never taken from the request. Rules: at least one document, at most `portal.mail.max-attachments` (10),
all of the same account.

Defaults send to a local MailHog server: `docker compose up -d`, then read the mails at http://localhost:8025.
For a real SMTP server set environment variables, for example:

    MAIL_HOST=smtp.example.com MAIL_PORT=587 MAIL_USER=me MAIL_PASSWORD=secret \
    MAIL_AUTH=true MAIL_STARTTLS=true MAIL_FROM=noreply@yourdomain.com

The demo customer's address is `sample.customer@example.com` - change it in the `customers` table to
receive test mails yourself.

## Logging

Configured in `src/main/resources/logback-spring.xml`. Files go to `./logs` (override with `LOG_DIR`),
roll daily and at 10 MB, are gzipped into `logs/archive` and deleted after 30 days (audit.log: 90).

| File | Content |
|---|---|
| `application.log` | everything (root INFO, `com.example.portal` DEBUG) |
| `error.log` | ERROR level only, with stack traces |
| `mail.log` | e-mail preparation, success, rejection and SMTP failures |
| `audit.log` | LOGIN_SUCCESS / LOGIN_FAILED / LOGOUT, CONTRACT_SEARCH, PDF_REQUEST, MAIL_REQUEST / MAIL_SENT / MAIL_REJECTED / MAIL_FAILED |
| `report.log` | JasperReports compile and PDF generation (timing, pages, size) |
| `access.log` | one line per HTTP request: method, path, status, duration, client IP |
| `sql.log` | Hibernate SQL, only when env `LOG_SQL_LEVEL=DEBUG` |

Each line carries a request id and the logged-in user, so one request can be followed across files:

    2026-12-14 10:15:02.114 INFO  [http-nio-8080-exec-3] [req:9f3c1a7e] [user:demo] portal.mail - E-mail SENT ...

Passwords are never logged, e-mail addresses are masked (`s*****@example.com`), and line breaks in logged
values are replaced so user input cannot fake extra log lines.

## UI

Plain Thymeleaf + one stylesheet, no external fonts, CDNs or build step.

- `static/css/portal.css` - design tokens at the top (`:root`): change `--brand` / `--accent` to re-theme the whole portal.
  The dark theme follows the operating system setting (`prefers-color-scheme`).
- `templates/fragments/layout.html` - shared head, sidebar, top bar and alert fragments.
- `static/js/portal.js` - optional enhancements on the results table (select all, selected count, confirm before e-mailing).
- The brand mark in the sidebar is the first letter of `portal.brand-name`.

### Themes

The project ships with `portal.theme=banner`. Set `portal.theme` in `application.properties` (or env `PORTAL_THEME`) and restart to change it:

| Value | Look |
|---|---|
| `default` | Dark sidebar, teal accent, follows the OS light/dark setting |
| `banner` | Default: red header band with menu + user + Sign out, warm white page, large rounded inputs, centred sign-in card. Colour tokens are at the top of `banner.css`; put your own logo in `static/img/` and set `portal.logo-url=/img/logo.png` |
| `airy` | Light, top navigation, ultramarine accent, rounded and spacious |
| `console` | Always dark, compact and data-dense, emerald accent, monospace figures |
| `classic` | Navy header band, gold accent, serif headings, square corners |

A theme is one small CSS file in `static/css/themes/` that only overrides the colour/size tokens and a few rules
from `portal.css`. To make your own, copy `airy.css`, rename it, and set `portal.theme` to its file name without `.css`.

## Customising

- Brand text: `portal.brand-name` in `application.properties`, or put your own logo `<img>` in `templates/fragments/layout.html`.
- Auth: `AuthService` is a single demo user. Swap for LDAP/DB/Spring Security.
- Data: MySQL tables are mapped by the entities in `entity/` (see `db/init/01-schema.sql`). Add more columns to the
  entity and the JRXML fields to show them on the PDF.
- Mail: see the E-mail section above (`MailService`).
