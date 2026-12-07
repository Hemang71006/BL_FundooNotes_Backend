# Fundoo Notes Backend

Fundoo Notes Backend is a Java Spring Boot REST API for a Google Keep-style note-taking application. It supports registration, email verification, JWT authentication, notes, labels, reminders, search, password recovery, caching, messaging, note colors, and Excel import/export.

This project is part of the Bridgelabz Java Backend training program. Features are developed on `feature/*` branches, integrated into `develop`, and documented on `main`.

---

## Table of Contents

- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Prerequisites](#prerequisites)
- [Configuration](#configuration)
- [Security Model](#security-model)
- [Caching and Messaging](#caching-and-messaging)
- [Run the Full Project (Frontend + Backend)](#run-the-full-project-frontend--backend)
- [Run the Backend Only](#run-the-backend-only)
- [Run Tests](#run-tests)
- [API Overview](#api-overview)
- [Troubleshooting](#troubleshooting)
- [Roadmap](#roadmap)
- [Author](#author)

---

## Features

- Registration with BCrypt password hashing and email verification.
- Stateless JWT authentication with Redis-backed logout blacklisting.
- Owner-scoped notes with pin, archive, trash, restore, and custom colors.
- Labels, note-label associations, and label colors.
- Keyword, status, and label search restricted to the authenticated owner.
- Password recovery with email OTPs and Redis rate limiting.
- Centralized exception handling with consistent JSON errors.
- RabbitMQ reminders, Redis caching, and Spring Batch Excel import/export.
- Local Mailpit SMTP by default with an optional Gmail profile.
- Explicit-origin CORS for the React frontend.

---

## Tech Stack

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
| `config` | Security, Redis, JMS, RabbitMQ, mail, scheduler, and web configuration |
| `controller` | REST endpoints |
| `dto.request` / `dto.response` | Request validation and API response models |
| `entity` | JPA entities |
| `event` | Registration and reminder events |
| `exception` | `GlobalExceptionHandler` and error mapping |
| `messaging` | JMS and RabbitMQ producers and consumers |
| `redis` | OTPs, token blacklist, caches, and rate-limit counters |
| `repository` | Spring Data JPA repositories |
| `security` | JWT service, filter, and security error responses |
| `service` / `service.impl` | Business interfaces and implementations |
| `util` | Time helpers such as reminder clock handling |
| `validation` | Custom constraint validators |

---

## Prerequisites

- JDK 21
- MySQL 8.x
- Redis
- RabbitMQ
- Mailpit or another local SMTP server
- Docker Desktop (recommended for Redis, RabbitMQ, and Mailpit)
- Node.js and `npm.cmd` (only for the frontend)

No separate Maven installation is required; `mvnw.cmd` is included.

---

## Configuration

Settings live in `src/main/resources/application.properties`. A committed `.env.example` contains placeholders only.

Spring Boot does not automatically load `.env` files. Export the variables in your shell or IDE, and never commit real secrets.

| Variable | Default | Purpose |
|---|---|---|
| `DB_USERNAME` | `root` | MySQL username |
| `DB_PASSWORD` | required | MySQL password |
| `JWT_SECRET` | required | Base64-encoded HMAC signing secret |
| `SPRING_PROFILES_ACTIVE` | `local` | Spring profile; use `gmail` for Gmail SMTP |
| `MAIL_HOST` | `localhost` | SMTP host |
| `MAIL_PORT` | `1025` | SMTP port |
| `MAIL_FROM` | `noreply@fundoonotes.local` | Sender address |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Allowed frontend origins |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |
| `RABBITMQ_HOST` | `localhost` | RabbitMQ host |
| `RABBITMQ_PORT` | `5672` | AMQP port |

---

## Security Model

- Passwords are hashed with BCrypt; registration creates a pending account that cannot log in until email verification succeeds.
- Authentication is stateless JWT over HMAC. Tokens expire after 24 hours (`jwt.expiration=86400000`), and no HTTP session is created.
- Public endpoints are registration, login, email verification, resend verification, forgot password, and reset password. Every other route requires `Authorization: Bearer <jwt>`.
- `JwtAuthenticationFilter` validates the signature and expiry, rejects blacklisted tokens, and returns `403` for accounts that are still unverified.
- Logout blacklists the token in Redis until its natural expiry, so replay after logout is rejected.
- Verification tokens are random, single-use, stored as SHA-256 hashes, and expire after 24 hours. Resend responses are deliberately generic to limit account enumeration.
- Verification resends and password reset requests use Redis fixed-window counters keyed by hashed email and client IP (5 per email, 20 per IP, 15-minute window). Redis failures fail closed with `503`.
- Password reset uses a six-digit OTP stored for 15 minutes; request responses are generic whether or not the account exists.
- CORS accepts an explicit comma-separated origin list. Wildcards are rejected; `OPTIONS` preflight requests are permitted.
- CSRF, form login, and HTTP Basic are disabled because the API is token-based and browser-session-free.
- Security-generated `401`/`403` responses use the same JSON error shape as application errors:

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

## Caching and Messaging

Spring Cache is backed by Redis with a ten-minute entry TTL. Null values are never cached, and cache writes are synchronous so a mutation is visible before the service call returns.

| Cache | Key | Contents |
|---|---|---|
| `activeNotes` | user id | A user's active notes |
| `archivedNotes` | user id | A user's archived notes |
| `trashedNotes` | user id | A user's trashed notes |
| `noteById` | user id + note id | A single note |

Every note mutation (create, update, pin, archive, trash, restore, delete) and the batch import writer clears all entries in all four caches, so no stale list or single-note entry survives a write.

Cached values use a versioned JSON envelope rather than Java serialization or polymorphic class names. The envelope carries a version, an allowlisted type name (`string`, `noteResponse`, `noteResponseList`), and the value; timestamps are ISO strings. This keeps Redis readable and avoids deserialization gadgets when cached DTOs change.

Redis is also used for data that must not live in MySQL:

- `fundoo:otp:` — password reset OTPs.
- `fundoo:blacklist:` — hashed JWT identifiers revoked by logout.
- `fundoo:ratelimit:` — fixed-window counters for verification and reset requests.

Messaging is split into two paths:

- **Registration email:** an embedded ActiveMQ JMS queue (`user.registration.queue`) delivers verification email asynchronously after the registration transaction commits.
- **Reminders:** a reminder event is published to RabbitMQ (`fundoo.notes.exchange`, routing key `reminder.requested`, queue `fundoo.notes.reminder.queue`) after commit, with three retrying attempts and exponential backoff. RabbitMQ is only a wake-up optimization; a database poller runs every 10 seconds in batches of 100 to recover due reminders after restarts or missed messages.

---

## Run the Full Project (Frontend + Backend)

A PowerShell runner starts the whole local stack with one command:

```text
D:\Bridgelabz_Java\fundoo.ps1
```

It starts Docker containers (`fundoo-redis`, `fundoo-rabbitmq`, `fundoo-mailpit-it`), the `MySQL80` service, the Spring Boot backend on port `8080`, and the Vite frontend on port `5173`.

### Before the first run

- The frontend repository must exist at `D:\Bridgelabz_Java\BL_FundooNotes_Frontend`.
- Frontend dependencies must be installed once:

```powershell
cd D:\Bridgelabz_Java\BL_FundooNotes_Frontend
npm.cmd install
```

- Set `DB_PASSWORD` and `JWT_SECRET` in the PowerShell session, or let the runner prompt for them.

### Start, inspect, and stop

Run these from `D:\Bridgelabz_Java`:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass

.\fundoo.ps1 start
.\fundoo.ps1 status
.\fundoo.ps1 logs backend 100
.\fundoo.ps1 logs frontend 100
.\fundoo.ps1 stop
```

| Service | URL |
|---|---|
| Frontend | http://localhost:5173 |
| Backend | http://localhost:8080 |
| API base | http://localhost:8080/api |
| Mailpit UI | http://localhost:8025 |
| RabbitMQ UI | http://localhost:15672 |

`stop` stops only the backend and frontend. Docker containers, MySQL, Redis, RabbitMQ, and Mailpit stay running.

### Without the runner

Start the backend using the steps in [Run the Backend Only](#run-the-backend-only), then open a second terminal for the frontend:

```powershell
cd D:\Bridgelabz_Java\BL_FundooNotes_Frontend
npm.cmd run dev
```

---

## Run the Backend Only

1. Create the database once:

```sql
CREATE DATABASE IF NOT EXISTS fundoo_notes_db;
```

2. Start MySQL, Redis, RabbitMQ, and Mailpit. With Docker:

```powershell
docker start fundoo-redis fundoo-rabbitmq fundoo-mailpit-it
```

3. Set the required environment variables:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<db-password>"
$env:JWT_SECRET = "<base64-encoded-random-secret>"
$env:SPRING_PROFILES_ACTIVE = "local"
```

4. Start the backend:

```powershell
.\mvnw.cmd spring-boot:run
```

The API is available at `http://localhost:8080/api`.

---

## Run Tests

```powershell
.\mvnw.cmd test
```

Integration tests expect MySQL, Redis, RabbitMQ, and Mailpit to be running.

---

## API Overview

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
| `GET` | `/api/notes/reminders/upcoming` | List upcoming reminders |
| `GET` | `/api/notes/{noteId}/reminders` | List reminders for a note |
| `PUT` | `/api/notes/reminders/{id}` | Update a reminder |
| `PATCH` | `/api/notes/reminders/{id}/cancel` | Cancel a reminder |
| `PATCH` | `/api/notes/reminders/{id}/complete` | Complete a reminder |
| `DELETE` | `/api/notes/reminders/{id}` | Delete a reminder |
| `POST` | `/api/batch/import` | Start an Excel import job |
| `GET` | `/api/batch/status/{executionId}` | Get import status |
| `GET` | `/api/batch/export` | Export notes as XLSX |

All endpoints except registration, login, email verification, and password recovery require `Authorization: Bearer <jwt>`.

---

## Troubleshooting

| Symptom | Check |
|---|---|
| Application fails at startup with an unresolved placeholder | Set `DB_PASSWORD` and `JWT_SECRET` in the environment before starting |
| Database connection refused | MySQL is listening on `3306`, the database is `fundoo_notes_db`, and `DB_USERNAME` / `DB_PASSWORD` are correct |
| Redis errors, or verification/reset returns `503` | Redis is reachable at `REDIS_HOST:REDIS_PORT`; throttling fails closed when Redis is down |
| Verification/reset returns `429` | The per-email or per-IP fixed-window limit was exceeded; wait for the 15-minute window |
| Gmail login fails | Use a Google App Password, not the normal account password |
| Email not delivered | Check `MAIL_HOST`, `MAIL_PORT`, authentication, STARTTLS, and `MAIL_FROM`; open the Mailpit UI at `http://localhost:8025` |
| Verification link is rejected | Tokens are single-use and expire after 24 hours; request a new link |
| CORS blocked | Add the exact frontend origin to `CORS_ALLOWED_ORIGINS`; wildcards are rejected |
| `401 Unauthorized` | Supply a valid, unexpired, non-blacklisted bearer token; log in again after logout |
| `403 Forbidden` right after login | The account is still pending email verification |
| Excel import rejected | Upload a valid `.xlsx` file of at most 1 MiB in the multipart field `file` |
| Port `8080` or `5173` already in use | Stop the other instance, then check `.\fundoo.ps1 status` |
| Runner stops because a container does not exist | It starts existing containers only; create `fundoo-redis`, `fundoo-rabbitmq`, and `fundoo-mailpit-it` first |
| Frontend fails to start | Run `npm.cmd install` in `BL_FundooNotes_Frontend` once |

---

## Roadmap

- Validate a production deployment with managed MySQL, Redis, and RabbitMQ, external SMTP, and TLS behind a reverse proxy.
- Replace `spring.jpa.hibernate.ddl-auto=update` with versioned migrations (Flyway or Liquibase).
- Resolve client IPs from trusted proxy headers so rate limits work correctly behind a load balancer.
- Make reminder delivery idempotent to prevent duplicate email after ambiguous SMTP failures.
- Add refresh-token rotation with short-lived access tokens.
- Add metrics, distributed tracing, and structured JSON logs.
- Publish an OpenAPI contract and add contract tests for the REST API.
- Automate frontend end-to-end tests against the running backend.

---

## Author

**Hemang**

**Repository:** https://github.com/Hemang71006/BL_FundooNotes_Backend
