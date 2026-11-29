# Fundoo Notes Backend

Fundoo Notes Backend is a Java Spring Boot REST API for a Google Keep-style note-taking application. It supports registration, email verification, JWT authentication, notes, labels, reminders, search, password recovery, caching, messaging, note colors, and Excel import/export.

This project is part of the Bridgelabz Java Backend training program. Features are developed on `feature/*` branches, integrated into `develop`, and documented on `main`.

---

## Main Features

- Validated registration with BCrypt password hashing and pending-account email verification.
- Single-use, expiring, SHA-256-hashed verification tokens stored in MySQL.
- Generic resend responses and Redis-backed verification resend limits.
- Stateless JWT authentication with Redis-backed logout blacklisting.
- Owner-scoped notes with optional user-selected hex colors.
- Label creation, updates, deletion, colors, and note-label associations.
- Keyword, status, and label search restricted to the authenticated owner.
- Password recovery with one-time passwords, email delivery, and Redis throttling.
- Centralized exception handling with a consistent JSON error response.
- AOP and web-interceptor logging.
- Asynchronous registration-email delivery over an embedded JMS broker.
- RabbitMQ reminder wake-ups with database-backed recovery polling.
- Redis note caching and temporary OTP/token storage.
- Spring Batch XLSX import and Apache POI XLSX export.
- Explicit-origin CORS with JWT-protected APIs.
- Local Mailpit SMTP default and an optional Gmail SMTP profile.

---

## Technology Stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.2 |
| Web | Spring MVC |
| Security | Spring Security, JJWT 0.13.0 |
| Persistence | Spring Data JPA, Hibernate, MySQL Connector/J |
| Validation | Jakarta Bean Validation |
| Messaging | Embedded ActiveMQ JMS, RabbitMQ / Spring AMQP |
| Cache and temporary data | Redis, Spring Cache |
| Batch and Excel | Spring Batch, Apache POI 5.4.1 |
| Mail | Spring Boot Mail (SMTP) |
| AOP and logging | Spring AOP, SLF4J, Logback |
| Testing | JUnit 5, Spring Boot Test, Mockito, Spring Security Test |
| Build | Maven Wrapper (`mvnw.cmd`) |

---

## Architecture

Requests pass through controllers, validated DTOs, services, and repositories. Cross-cutting components include JWT security, CORS, Redis caching, messaging, AOP logging, and centralized exception handling.

```text
Client
  |
  v
REST Controllers -> Request DTO Validation -> Service Layer
                                             |      |
                                             v      v
                                        Cache Layer  Messaging Layer
                                             |      |         |
                                             v      v         v
                                           Redis   JMS    RabbitMQ
                                             |
                                             v
                                        MySQL
```

Major packages under `src/main/java/com/fundoonotes`:

| Package | Responsibility |
|---|---|
| `aspect` | Logging and performance aspects |
| `batch` | Spring Batch import, processor, writer, and XLSX validation |
| `config` | Security, Redis, JMS, RabbitMQ, mail, and web configuration |
| `controller` | REST endpoints |
| `dto.request` / `dto.response` | Request validation and API response models |
| `entity` | JPA entities |
| `event` | Registration and reminder events |
| `exception` | `GlobalExceptionHandler` and error mapping |
| `messaging` | JMS and RabbitMQ producers/consumers |
| `redis` | OTPs, token blacklist, caches, and rate-limit counters |
| `repository` | Spring Data JPA repositories |
| `security` | JWT service, filter, and security error responses |
| `service` / `service.impl` | Business interfaces and implementations |

---

## Prerequisites

- JDK 21
- Git
- MySQL 8.x
- Redis
- RabbitMQ
- A local SMTP server such as Mailpit, or Gmail credentials for the optional profile
- Windows PowerShell, or an equivalent shell

No separate Maven installation is required; `mvnw.cmd` is included.

---

## Configuration

Primary settings are in `src/main/resources/application.properties`. A committed `.env.example` contains placeholders only. Spring Boot does not automatically load `.env` files, so keep any real `.env` file untracked and export its variables into your shell or IDE.

| Variable | Default | Purpose |
|---|---:|---|
| `DB_USERNAME` | `root` | MySQL username |
| `DB_PASSWORD` | required | MySQL password |
| `JWT_SECRET` | required | Base64-encoded HMAC signing secret |
| `SPRING_PROFILES_ACTIVE` | `local` | Active Spring profile; use `gmail` for Gmail SMTP |
| `MAIL_HOST` | `localhost` | SMTP host |
| `MAIL_PORT` | `1025` | SMTP port |
| `MAIL_USERNAME` | empty | SMTP username |
| `MAIL_PASSWORD` | empty | SMTP password or Google App Password |
| `MAIL_SMTP_AUTH` | `false` | Enable SMTP authentication |
| `MAIL_SMTP_STARTTLS_ENABLE` | `false` | Enable STARTTLS |
| `MAIL_FROM` | `noreply@fundoonotes.local` | Sender address; must be explicit outside local/dev/test |
| `PASSWORD_RESET_URL` | `http://localhost:5173` | Password reset frontend URL |
| `EMAIL_VERIFICATION_URL` | `http://localhost:5173/verify-email` | Verification frontend URL; the token is appended as `?token=...` |
| `EMAIL_VERIFICATION_EXPIRATION_HOURS` | `24` | Verification token lifetime |
| `EMAIL_VERIFICATION_EMAIL_LIMIT` | `5` | Resend requests per email per window |
| `EMAIL_VERIFICATION_IP_LIMIT` | `20` | Resend requests per IP per window |
| `EMAIL_VERIFICATION_WINDOW_MINUTES` | `15` | Fixed rate-limit window |
| `PASSWORD_RESET_EMAIL_LIMIT` | `5` | Reset requests per email per window |
| `PASSWORD_RESET_IP_LIMIT` | `20` | Reset requests per IP per window |
| `PASSWORD_RESET_WINDOW_MINUTES` | `15` | Fixed reset rate-limit window |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated explicit origins |
| `RABBITMQ_HOST` | `localhost` | RabbitMQ host |
| `RABBITMQ_PORT` | `5672` | AMQP port |
| `RABBITMQ_USERNAME` | `guest` | RabbitMQ username |
| `RABBITMQ_PASSWORD` | `guest` | RabbitMQ password |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |

Never commit real passwords, JWT secrets, app passwords, tokens, or database dumps.

### Mail profiles

The default `local` profile uses Mailpit at `localhost:1025` without SMTP authentication.

To use Gmail, activate the profile and supply a Google App Password:

```powershell
$env:SPRING_PROFILES_ACTIVE = "gmail"
$env:MAIL_USERNAME = "<your-address@gmail.com>"
$env:MAIL_PASSWORD = "<google-app-password>"
$env:MAIL_FROM = "<your-address@gmail.com>"
```

These values are read from the environment. Real Gmail delivery requires valid credentials and has not been validated in this repository's automated tests.

---

## Database Setup

```sql
CREATE DATABASE fundoo_notes_db;

CREATE USER 'fundoo_app'@'localhost' IDENTIFIED BY '<choose-a-strong-password>';
GRANT ALL PRIVILEGES ON fundoo_notes_db.* TO 'fundoo_app'@'localhost';
FLUSH PRIVILEGES;
```

The application uses `spring.jpa.hibernate.ddl-auto=update` and Spring Batch schema initialization for local development. Use reviewed migrations for production.

---

## Running and Testing

```powershell
$env:DB_USERNAME = "fundoo_app"
$env:DB_PASSWORD = "<db-password>"
$env:JWT_SECRET = "<base64-encoded-random-secret>"
$env:SPRING_PROFILES_ACTIVE = "local"

.\mvnw.cmd spring-boot:run
```

Run the full test suite:

```powershell
.\mvnw.cmd test
```

Some tests use local infrastructure. Start MySQL, Redis, RabbitMQ, and Mailpit before relying on full integration-test results.

---

## Authentication and Email Verification

Public endpoints:

- `POST /api/users/register`
- `POST /api/auth/login`
- `POST /api/auth/verify-email`
- `POST /api/auth/resend-verification-email`
- `POST /api/auth/forgot-password`
- `POST /api/auth/reset-password`

All other endpoints require `Authorization: Bearer <jwt>`.

Registration creates a pending account and emails a verification link. `POST /api/auth/verify-email` accepts `{ "token": "..." }`; the token is single-use and expires after 24 hours. `POST /api/auth/resend-verification-email` accepts `{ "email": "..." }` and always returns the same generic acceptance message to reduce account enumeration. Resends are rate limited in Redis using hashed email and IP keys.

Legacy accounts whose `email_verified` column is `NULL` remain valid so existing users are not locked out.

### Password recovery

`POST /api/auth/forgot-password` checks Redis limits before user lookup, stores a six-digit OTP for 15 minutes when the account exists, and returns a generic message. `POST /api/auth/reset-password` accepts `email`, `otp`, and `newPassword`.

---

## Notes, Labels, Colors, and Excel

### Notes and labels

Notes and labels are owner-scoped. Note requests accept an optional `color` field in `#RRGGBB` form; blank values clear the color. Label requests accept the same strict hex format.

### Search and reminders

`GET /api/notes/search` accepts optional `keyword`, `labelId`, and `status`. Reminder times are validated in `Asia/Kolkata`, published to RabbitMQ after commit, and recovered by a database polling job.

### Excel

- `POST /api/batch/import`: multipart field `file`; `.xlsx` only, maximum 1 MiB.
- `GET /api/batch/status/{executionId}`: owner-scoped job status.
- `GET /api/batch/export` or `/api/batch/export/{userId}`: download `fundoo-notes.xlsx`.

---

## Endpoint Overview

Paths are relative to `http://localhost:8080`.

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/users/register` | Register a pending account |
| `POST` | `/api/auth/verify-email` | Consume an email verification token |
| `POST` | `/api/auth/resend-verification-email` | Request a new verification link |
| `POST` | `/api/auth/login` | Receive a JWT |
| `POST` | `/api/auth/logout` | Blacklist the current token |
| `POST` | `/api/auth/forgot-password` | Request a reset OTP |
| `POST` | `/api/auth/reset-password` | Reset a password |
| `POST` | `/api/notes` | Create a note |
| `GET` | `/api/notes` | List active notes |
| `GET` | `/api/notes/archived` | List archived notes |
| `GET` | `/api/notes/trash` | List trashed notes |
| `GET` | `/api/notes/{id}` | Get one note |
| `GET` | `/api/notes/search` | Search notes |
| `PUT` | `/api/notes/{id}` | Update a note |
| `DELETE` | `/api/notes/{id}` | Permanently delete a note |
| `PATCH` | `/api/notes/{id}/pin` | Pin a note |
| `PATCH` | `/api/notes/{id}/unpin` | Unpin a note |
| `PATCH` | `/api/notes/{id}/archive` | Archive a note |
| `PATCH` | `/api/notes/{id}/unarchive` | Unarchive a note |
| `PATCH` | `/api/notes/{id}/trash` | Move a note to trash |
| `PATCH` | `/api/notes/{id}/restore` | Restore a note |
| `POST` | `/api/labels` | Create a label |
| `GET` | `/api/labels` | List labels |
| `PUT` | `/api/labels/{id}` | Update a label |
| `DELETE` | `/api/labels/{id}` | Delete a label |
| `POST` | `/api/notes/{noteId}/labels/{labelId}` | Attach a label |
| `DELETE` | `/api/notes/{noteId}/labels/{labelId}` | Detach a label |
| `POST` | `/api/notes/{noteId}/reminders` | Create a reminder |
| `GET` | `/api/notes/reminders` | List reminders |
| `PUT` | `/api/notes/reminders/{id}` | Update a reminder |
| `PATCH` | `/api/notes/reminders/{id}/cancel` | Cancel a reminder |
| `PATCH` | `/api/notes/reminders/{id}/complete` | Complete a reminder |
| `DELETE` | `/api/notes/reminders/{id}` | Delete a reminder |
| `POST` | `/api/batch/import` | Start an Excel import job |
| `GET` | `/api/batch/status/{executionId}` | Get import status |
| `GET` | `/api/batch/export` | Export notes as XLSX |

---

## Error Response Format

Errors use a consistent JSON shape:

```json
{
  "timestamp": "2026-11-29T10:15:30Z",
  "status": 401,
  "error": "Unauthorized",
  "message": "Unauthorized",
  "path": "/api/notes",
  "validationErrors": {}
}
```

Validation failures populate `validationErrors` with field-name-to-message entries.

---

## Database Cleanup

`scripts/cleanup-e2e-data.sql` removes only known synthetic E2E/integration accounts and their dependent rows. It uses a temporary table, a transaction, and child-before-parent deletes; it does not truncate tables or disable foreign keys.

Back up the database first:

```powershell
mysqldump -u root -p --single-transaction --routines --triggers --hex-blob fundoo_notes_db > fundoo_notes_db_backup.sql
```

Review the `users_to_remove` count printed by the script before relying on its result.

---

## Git Workflow

- `main`: stable documentation and release history.
- `develop`: integration branch for completed features.
- `feature/*`: individual features, tested before merge.

Commit messages start with `[Hemang]:`. README-only changes on `main` are not merged from `develop`.

---

## Troubleshooting

| Symptom | Check |
|---|---|
| Database connection refused | MySQL port `3306`, database name, and credentials |
| Redis errors | Redis is listening on `REDIS_HOST:REDIS_PORT` |
| Reset/verification returns `503` | Redis is required; throttling fails closed |
| Reset/verification returns `429` | The email or IP fixed-window limit was exceeded |
| Gmail login fails | Use a Google App Password, not the normal account password |
| Email not delivered | Check SMTP host, port, authentication, STARTTLS, and sender |
| Verification link invalid | The token is single-use and expires after 24 hours; request a new link |
| CORS blocked | Add the exact frontend origin; wildcard origins are rejected |
| `401 Unauthorized` | Supply a valid, unexpired, non-blacklisted bearer token |
| Excel import rejected | Use a valid `.xlsx` file no larger than 1 MiB |

---

## Limitations

- Production deployment has not been validated here.
- `ddl-auto=update` is a local-development convenience.
- Fixed-window throttling depends on Redis availability.
- Client IP identity uses `getRemoteAddr()`; proxy headers are not trusted.
- Reminder delivery can duplicate email after ambiguous SMTP failures.
- Excel uploads use temporary local storage during batch startup.
- Real Gmail delivery requires externally supplied credentials.

---

## Author

**Hemang**

**Repository:** https://github.com/Hemang71006/BL_FundooNotes_Backend
