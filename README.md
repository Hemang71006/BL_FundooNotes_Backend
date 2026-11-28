# Fundoo Notes Backend

Fundoo Notes Backend is a Java Spring Boot REST API for a Google Keep-style note-taking application. It supports user registration, JWT authentication, notes, labels, search, reminders, password recovery, caching, messaging, and Excel import/export.

This project is part of the Bridgelabz Java Backend training program. It is developed feature by feature with Git branches, tested independently, and integrated into `develop`. This README documents the backend implementation as integrated on `develop`; `main` is used for stable project documentation.

---

## Main Features

- User registration with validated request DTOs and BCrypt password hashing.
- Stateless authentication with JSON Web Tokens (JWT) and Redis-backed logout blacklisting.
- Owner-scoped note create, read, update, delete, pin, archive, trash, and restore operations.
- Label creation, updates, deletion, and note-label associations.
- Note search by optional keyword, label ID, and status.
- Password recovery using one-time passwords (OTPs), email delivery, and Redis-backed throttling.
- Centralized exception handling with a consistent JSON error response shape.
- Request and service logging with Spring AOP and a web interceptor.
- Asynchronous registration-email handling with JMS and an embedded ActiveMQ broker.
- RabbitMQ reminder wake-ups with database-backed recovery polling.
- Redis note caching and temporary OTP/token storage.
- Spring Batch XLSX note import and Apache POI XLSX export.
- Configurable, explicit-origin CORS with JWT-protected APIs.
- Owner-scoped reminders validated in `Asia/Kolkata`.

---

## Technology Stack

Versions below are taken directly from `pom.xml` where an explicit version is present. Other Spring dependencies are managed by the Spring Boot parent.

| Area | Technology / Version |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.2 |
| Web | Spring MVC (`spring-boot-starter-webmvc`) |
| Security | Spring Security |
| Authentication | JJWT 0.13.0 |
| Persistence | Spring Data JPA, Hibernate, MySQL Connector/J |
| Validation | Jakarta Bean Validation |
| Messaging | JMS with embedded ActiveMQ, RabbitMQ / Spring AMQP |
| Cache and temporary data | Redis, Spring Cache |
| Batch | Spring Batch |
| Excel | Apache POI 5.4.1 |
| Mail | Spring Boot Mail (SMTP) |
| AOP and logging | Spring AOP, SLF4J, Logback |
| Testing | JUnit 5, Spring Boot Test, Mockito, Spring Security Test |
| Build | Maven Wrapper (`mvnw.cmd`) |
| Version control | Git and GitHub |

---

## Architecture and Package Structure

Requests pass through controllers, validated DTOs, the service layer, and repositories. Cross-cutting components include JWT security, CORS, Redis caching, messaging, AOP logging, and centralized exception handling.

```text
Client
  |
  v
REST Controllers
  |
  v
Request DTO Validation
  |
  v
Service Layer
  |
  +---------+----------+
  |                    |
  v                    v
Cache Layer         Messaging Layer
  |                 /          \
  v                v            v
Redis             JMS         RabbitMQ
  |
  v
Repository Layer
  |
  v
MySQL
```

Major packages under `src/main/java/com/fundoonotes`:

| Package | Responsibility |
|---|---|
| `aspect` | Logging and performance aspects |
| `batch` | Spring Batch configuration, reader, processor, writer, and XLSX validation |
| `config` | Security, Redis, JMS, RabbitMQ, mail validation, web, and scheduler configuration |
| `controller` | REST controllers and endpoint mappings |
| `dto.request` / `dto.response` | Request validation and API response models |
| `entity` | JPA entities such as User, Note, Label, Reminder, and PasswordResetToken |
| `event` | Application events for registration and reminders |
| `exception` | `GlobalExceptionHandler` and shared error mapping |
| `messaging` | JMS producer/consumer and RabbitMQ producer/consumer |
| `redis` | Redis operations for OTPs, blacklisted tokens, caches, and rate-limit counters |
| `repository` | Spring Data JPA repositories |
| `security` | JWT service, JWT filter, and standardized security error responses |
| `service` / `service.impl` | Business interfaces and implementations |
| `util` / `validation` | Time helpers and custom validation annotations |
| `FundooNotesBackendApplication.java` | Spring Boot entry point |

Configuration lives in `src/main/resources/application.properties`.

---

## Prerequisites

Install or provide the following for local development:

- JDK 21
- Git
- Windows PowerShell (commands in this README use the included Maven Wrapper)
- MySQL 8.x or a compatible MySQL server
- Redis
- RabbitMQ
- A local SMTP server such as Mailpit
- An IDE such as IntelliJ IDEA, Eclipse, or VS Code (optional)

No separate Maven installation is required because `mvnw.cmd` is included. No separate ActiveMQ server is required because the project declares an embedded ActiveMQ broker dependency.

---

## External Service Dependencies

### MySQL

MySQL is the authoritative data store for users, notes, labels, reminders, password reset tokens, and Spring Batch metadata.

### Redis

Redis is used for:

- Password reset OTPs with expiration.
- Blacklisted JWTs until their remaining validity expires.
- Spring Cache entries with a ten-minute TTL.
- Atomic, fixed-window password recovery throttling counters.

### RabbitMQ

RabbitMQ carries reminder wake-up messages after a reminder transaction commits. The application also polls MySQL for due reminders, so database scheduling remains authoritative if broker publishing or consumption is temporarily unavailable.

### Mailpit / local SMTP

The local default SMTP endpoint is `localhost:1025`, which matches a typical Mailpit setup. SMTP authentication and STARTTLS are disabled by default for local development.

### ActiveMQ

The project uses a JMS queue named `user.registration.queue` for asynchronous registration email handling. An embedded broker is declared in `pom.xml`; there is no external ActiveMQ URL configured in `application.properties`.

---

## Database Setup

Create a database and a dedicated application user. Replace the placeholders with your own local values.

```sql
CREATE DATABASE fundoo_notes_db;

CREATE USER 'fundoo_app'@'localhost' IDENTIFIED BY '<choose-a-strong-password>';
GRANT ALL PRIVILEGES ON fundoo_notes_db.* TO 'fundoo_app'@'localhost';
FLUSH PRIVILEGES;
```

The application uses:

- `spring.jpa.hibernate.ddl-auto=update` for schema updates during development.
- `spring.batch.jdbc.initialize-schema=always` to initialize Spring Batch metadata tables in MySQL.

These settings are suitable for local development. Use a controlled migration strategy for production.

---

## Application Configuration

Primary settings are in `src/main/resources/application.properties`. Environment variables override the defaults shown below.

| Variable | Default | Purpose |
|---|---:|---|
| `DB_USERNAME` | `root` | MySQL username |
| `DB_PASSWORD` | none; required | MySQL password |
| `JWT_SECRET` | none; required | Base64-encoded HMAC signing secret |
| `SPRING_PROFILES_ACTIVE` | `local` | Active Spring profile or comma-separated profiles |
| `MAIL_HOST` | `localhost` | SMTP host |
| `MAIL_PORT` | `1025` | SMTP port |
| `MAIL_USERNAME` | empty | SMTP username, if required |
| `MAIL_PASSWORD` | empty | SMTP password, if required |
| `MAIL_SMTP_AUTH` | `false` | Enable SMTP authentication |
| `MAIL_SMTP_STARTTLS_ENABLE` | `false` | Enable STARTTLS |
| `MAIL_FROM` | `noreply@fundoonotes.local` | Sender address; explicitly required outside local/dev/test profiles |
| `PASSWORD_RESET_URL` | `http://localhost:5173` | Frontend URL included in password reset emails |
| `PASSWORD_RESET_EMAIL_LIMIT` | `5` | OTP requests allowed per email per window |
| `PASSWORD_RESET_IP_LIMIT` | `20` | OTP requests allowed per client IP per window |
| `PASSWORD_RESET_WINDOW_MINUTES` | `15` | Fixed throttling window in minutes |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated explicit browser origins |
| `RABBITMQ_HOST` | `localhost` | RabbitMQ host |
| `RABBITMQ_PORT` | `5672` | RabbitMQ AMQP port |
| `RABBITMQ_USERNAME` | `guest` | RabbitMQ username |
| `RABBITMQ_PASSWORD` | `guest` | RabbitMQ password |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |

Additional fixed settings include server port `8080`, JWT expiration `86400000` milliseconds, multipart limits of `1MB` per file and `2MB` per request, and a reminder recovery poll interval of `10000` ms.

### Safe `.env.example` usage

No `.env.example` file is committed in this repository. Spring Boot does not automatically load `.env` files, so keep any local `.env` file untracked and load it into the PowerShell session or IDE yourself.

A safe template contains placeholders only:

```dotenv
DB_USERNAME=fundoo_app
DB_PASSWORD=<db-password>
JWT_SECRET=<base64-encoded-random-secret>

MAIL_HOST=localhost
MAIL_PORT=1025
MAIL_FROM=<sender@example.com>
PASSWORD_RESET_URL=http://localhost:5173

REDIS_HOST=localhost
REDIS_PORT=6379
RABBITMQ_HOST=localhost
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=<rabbitmq-user>
RABBITMQ_PASSWORD=<rabbitmq-password>

CORS_ALLOWED_ORIGINS=http://localhost:5173
PASSWORD_RESET_EMAIL_LIMIT=5
PASSWORD_RESET_IP_LIMIT=20
PASSWORD_RESET_WINDOW_MINUTES=15
```

Never commit real passwords, JWT secrets, production connection strings, tokens, or personal data.

---

## Running the Backend Locally

Start MySQL, Redis, RabbitMQ, and Mailpit before starting the application.

Set variables in PowerShell for the current session:

```powershell
$env:DB_USERNAME = "fundoo_app"
$env:DB_PASSWORD = "<db-password>"
$env:JWT_SECRET = "<base64-encoded-random-secret>"
$env:SPRING_PROFILES_ACTIVE = "local"
$env:MAIL_FROM = "noreply@fundoonotes.local"
```

Build and run with the Maven Wrapper:

```powershell
.\mvnw.cmd clean install
.\mvnw.cmd spring-boot:run
```

The API listens on:

```text
http://localhost:8080
```

---

## Running Tests

Run the complete suite:

```powershell
.\mvnw.cmd test
```

Or clean and test:

```powershell
.\mvnw.cmd clean test
```

Some tests connect to local infrastructure. Start MySQL, Redis, RabbitMQ, and Mailpit and provide the required environment variables before relying on a full integration-test result.

---

## Authentication and JWT

Public endpoints:

- `POST /api/users/register`
- `POST /api/auth/login`
- `POST /api/auth/forgot-password`
- `POST /api/auth/reset-password`
- `OPTIONS /**` for CORS preflight

All other endpoints require:

```http
Authorization: Bearer <jwt>
```

The application uses stateless sessions and disables CSRF because authentication is token-based. `POST /api/auth/login` returns a `LoginResponse` containing `token`, `tokenType`, `email`, and `message`. Tokens expire after 24 hours by default. `POST /api/auth/logout` adds the current token's hash to a Redis blacklist for its remaining validity.

Missing, invalid, expired, or blacklisted tokens produce a standardized HTTP `401` JSON body rather than an empty error response.

---

## Password Recovery and Throttling

1. `POST /api/auth/forgot-password` accepts an `email`.
2. Rate limits are checked before any user lookup.
3. If the email is registered, a six-digit OTP is stored in Redis with a 15-minute expiry and sent by email.
4. The endpoint always returns the same generic acceptance message to reduce account enumeration.
5. `POST /api/auth/reset-password` accepts `email`, a six-digit `otp`, and `newPassword` of at least eight characters.

Throttling details:

- Email bucket: default `5` requests per 15 minutes.
- Client IP bucket: default `20` requests per 15 minutes.
- Counters use an atomic Redis `INCR` plus `PEXPIRE` fixed window.
- Email and IP subjects are SHA-256 hashed before being used as counter keys.
- Client identity comes from `HttpServletRequest.getRemoteAddr()`; `X-Forwarded-For` is not trusted or configured.
- Exceeding a limit returns HTTP `429` with a generic message.
- Redis failure returns HTTP `503` so throttling fails closed rather than being disabled.

---

## CORS Configuration

CORS origins are explicit and configurable:

```powershell
$env:CORS_ALLOWED_ORIGINS = "http://localhost:5173,http://localhost:3000"
```

- Default: `http://localhost:5173`
- Multiple origins are comma-separated and trimmed.
- Wildcard origins such as `*` are rejected and prevent startup.
- Allowed methods: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`
- Allowed headers: `Authorization`, `Content-Type`, `Accept`
- Credentials are not allowed (`allowCredentials=false`).
- CORS preflight `OPTIONS /**` is permitted by Spring Security.

---

## Notes, Labels, Reminders, Search, and Excel

### Notes

Notes are owner-scoped by the authenticated user's email. Operations include create, list active notes, list archived notes, list trashed notes, fetch by ID, update, permanent delete, pin, unpin, archive, unarchive, move to trash, and restore.

### Labels

Users can create, list, update, and delete labels, and attach or detach labels from their own notes.

### Search

`GET /api/notes/search` accepts optional `keyword`, `labelId`, and `status` query parameters and returns only the authenticated user's matching notes.

### Reminders

Reminder date-times are validated as future times in `Asia/Kolkata`. Persisted reminders publish a RabbitMQ wake-up after transaction commit, and a scheduler polls MySQL every ten seconds for due reminders. Reminders can be listed, updated, cancelled, completed, and deleted.

### Excel Import and Export

- Import: `POST /api/batch/import` with multipart field `file`.
- Only `.xlsx` files are accepted.
- The file must not exceed 1 MiB.
- Uploaded workbooks are validated before a Spring Batch job starts.
- Job status: `GET /api/batch/status/{executionId}`.
- Export: `GET /api/batch/export` or `GET /api/batch/export/{userId}`; an explicit user ID must match the authenticated user.

---

## API Endpoint Overview

All paths are relative to `http://localhost:8080`. Except where marked public, requests require a Bearer JWT.

### Users and Authentication

| Method | Endpoint | Description | Access |
|---|---|---|---|
| `POST` | `/api/users/register` | Register a new user | Public |
| `POST` | `/api/auth/login` | Authenticate and receive a JWT | Public |
| `POST` | `/api/auth/logout` | Blacklist the current token in Redis | Authenticated |
| `POST` | `/api/auth/forgot-password` | Request a password reset OTP | Public, throttled |
| `POST` | `/api/auth/reset-password` | Reset a password using email, OTP, and new password | Public |

### Notes and Search

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/notes` | Create a note |
| `GET` | `/api/notes` | List active notes |
| `GET` | `/api/notes/archived` | List archived notes |
| `GET` | `/api/notes/trash` | List trashed notes |
| `GET` | `/api/notes/{noteId}` | Get one note |
| `GET` | `/api/notes/search` | Search with optional `keyword`, `labelId`, and `status` |
| `PUT` | `/api/notes/{noteId}` | Update a note |
| `DELETE` | `/api/notes/{noteId}` | Permanently delete a note |
| `PATCH` | `/api/notes/{noteId}/pin` | Pin a note |
| `PATCH` | `/api/notes/{noteId}/unpin` | Unpin a note |
| `PATCH` | `/api/notes/{noteId}/archive` | Archive a note |
| `PATCH` | `/api/notes/{noteId}/unarchive` | Unarchive a note |
| `PATCH` | `/api/notes/{noteId}/trash` | Move a note to trash |
| `PATCH` | `/api/notes/{noteId}/restore` | Restore a note from trash |

### Labels

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/labels` | Create a label |
| `GET` | `/api/labels` | List labels |
| `PUT` | `/api/labels/{labelId}` | Update a label |
| `DELETE` | `/api/labels/{labelId}` | Delete a label |
| `POST` | `/api/notes/{noteId}/labels/{labelId}` | Attach a label to a note |
| `DELETE` | `/api/notes/{noteId}/labels/{labelId}` | Detach a label from a note |

### Reminders

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/notes/{noteId}/reminders` | Create a reminder |
| `GET` | `/api/notes/reminders` | List the user's reminders |
| `GET` | `/api/notes/reminders/upcoming` | List upcoming reminders |
| `GET` | `/api/notes/{noteId}/reminders` | List reminders for one note |
| `PUT` | `/api/notes/reminders/{reminderId}` | Update a reminder |
| `PATCH` | `/api/notes/reminders/{reminderId}/cancel` | Cancel a reminder |
| `PATCH` | `/api/notes/reminders/{reminderId}/complete` | Mark a reminder complete |
| `DELETE` | `/api/notes/reminders/{reminderId}` | Delete a reminder |

### Batch and Excel

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/batch/import` | Upload an XLSX file and start an import job |
| `GET` | `/api/batch/status/{executionId}` | Get owner-scoped job status |
| `GET` | `/api/batch/export` | Export the authenticated user's notes as XLSX |
| `GET` | `/api/batch/export/{userId}` | Export XLSX when the ID matches the authenticated user |

### Common Request Fields

| DTO | Fields |
|---|---|
| `RegisterRequest` | `firstName`, `lastName`, `email`, `password` |
| `LoginRequest` | `email`, `password` |
| `ForgotPasswordRequest` | `email` |
| `ResetPasswordRequest` | `email`, `otp`, `newPassword` |
| `NoteRequest` | `title`, optional `description` |
| `LabelRequest` | `name`, optional `color` |
| `ReminderRequest` | `reminderAt` |

---

## Error Response Format

Application exceptions, validation failures, and security-generated `401`/`403` responses use the same shape:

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

Validation failures populate `validationErrors` with a field-name-to-message map. Security responses use fixed messages `Unauthorized` and `Forbidden` so internal exception details are not exposed.

---

## Git Branch Workflow

- `main` — stable project branch and documentation history.
- `develop` — integration branch for completed backend features.
- `feature/*` — individual feature branches created from `develop`.

```text
main
  |
  └── develop
        |
        ├── feature/01-database-configuration
        ├── feature/02-user-management
        ├── feature/03-authentication-security
        ├── feature/04-note-management
        ├── feature/05-label-search-management
        ├── feature/06-password-recovery
        ├── feature/07-global-exception-handling
        ├── feature/08-logging-debugging
        ├── feature/09-jms-messaging
        ├── feature/10-rabbitmq-integration
        ├── feature/11-redis-integration
        ├── feature/12-caching-implementation
        ├── feature/13-spring-batch-excel
        ├── feature/14-aop-implementation
        ├── feature/15-advanced-architecture-integration
        ├── feature/16-cors-configuration
        ├── feature/17-reminder-integration
        └── feature/18-backend-improvements
```

Feature branches are tested before being merged into `develop`. Commit messages start with `[Hemang]:`.

---

## Troubleshooting

| Symptom | Check |
|---|---|
| MySQL connection refused | Confirm MySQL is running on port `3306`, the database exists, and `DB_USERNAME` / `DB_PASSWORD` are set |
| Redis connection errors | Confirm Redis is listening on `REDIS_HOST:REDIS_PORT` |
| Password reset returns `503` | Redis is required; throttling fails closed when Redis is unavailable |
| Password reset returns `429` | The email or IP fixed-window limit was exceeded |
| RabbitMQ warnings | Confirm RabbitMQ is listening on `RABBITMQ_PORT`; database polling will still recover due reminders |
| Mail validation fails at startup | Set a valid `MAIL_FROM`; the local fallback is rejected outside local/dev/test profiles |
| Email not delivered | Verify Mailpit or your SMTP server, port, authentication, and STARTTLS settings |
| Browser request blocked by CORS | Add the exact frontend origin to `CORS_ALLOWED_ORIGINS`; wildcard values are rejected |
| `401 Unauthorized` | Supply `Authorization: Bearer <jwt>` and confirm the token is neither expired nor logged out |
| `403 Forbidden` | Confirm the authenticated user is allowed to access that owner-scoped resource |
| Excel import rejected | Use a valid `.xlsx` workbook no larger than 1 MiB |
| Batch job status `404` | Confirm the execution ID and that the job was started by the authenticated user |
| Duplicate reminder emails | SMTP acceptance and database status updates are not atomic; retry behavior can produce duplicates |

Useful PowerShell connectivity checks:

```powershell
Test-NetConnection localhost -Port 3306
Test-NetConnection localhost -Port 6379
Test-NetConnection localhost -Port 5672
Test-NetConnection localhost -Port 1025
```

---

## Current Limitations and Deployment Considerations

- Production deployment has not been validated in this repository.
- No Docker Compose setup is included.
- `ddl-auto=update` and automatic Spring Batch schema initialization are development conveniences; use a reviewed migration strategy for production.
- CORS supports explicit origins only; wildcard origins are intentionally rejected.
- Password recovery throttling is a fixed window, not a sliding window, and depends on Redis availability.
- Client IP throttling uses `getRemoteAddr()`; reverse-proxy headers are not trusted without additional configuration.
- Redis must be secured because OTP keys contain normalized email addresses, while rate-limit and token-blacklist keys use hashes.
- Reminder delivery can duplicate emails after ambiguous SMTP failures.
- The embedded ActiveMQ broker is suitable for local development; a durable external broker should be evaluated for deployment.
- Excel uploads are written to temporary local files during batch startup; shared or containerized deployments need appropriate temporary storage.
- Secrets must be supplied externally at deployment time and never committed.

---

## Author

**Hemang**

**Repository:** https://github.com/Hemang71006/BL_FundooNotes_Backend
