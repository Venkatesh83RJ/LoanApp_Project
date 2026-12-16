# Secure Loan Management Platform

A real-world learning project built with **Java 17, Spring Boot 4.1.2, Gradle 9.1.0, PostgreSQL, Redis, Apache Kafka and Docker Compose**.

It models a secure loan application workflow:

1. A customer registers and authenticates.
2. The customer submits a loan application.
3. The application is saved in PostgreSQL.
4. An outbox event is committed in the same database transaction.
5. A background publisher sends the event to Kafka.
6. A Kafka consumer writes an idempotent audit record.
7. Redis handles rate limiting, refresh-token storage/revocation and short-lived loan-detail caching.
8. An administrator reviews and updates the loan status.

## 1. Architecture

```text
                  ┌─────────────────────────────┐
                  │       REST API Client       │
                  │       Postman / React       │
                  └──────────────┬──────────────┘
                                 │ HTTPS in production
                                 ▼
                  ┌─────────────────────────────┐
                  │       Spring Boot API       │
                  │  Spring Security + JWT      │
                  │  Validation + REST Layer   │
                  └───────┬──────────┬──────────┘
                          │          │
                 ┌────────▼───┐  ┌───▼────────────┐
                 │ PostgreSQL │  │     Redis      │
                 │ Users      │  │ Rate limiting  │
                 │ Loans      │  │ Refresh tokens │
                 │ Outbox     │  │ JWT revocation │
                 │ Audit      │  │ Loan cache     │
                 └────────┬───┘  └────────────────┘
                          │
                    Outbox poller
                          │
                          ▼
                  ┌─────────────────┐
                  │  Apache Kafka   │
                  │ loan.events.v1  │
                  └────────┬────────┘
                           │
                           ▼
                  ┌─────────────────┐
                  │ Kafka Consumer  │
                  │ Audit processor │
                  └────────┬────────┘
                           │
                           ▼
                       PostgreSQL
```

This is a modular monolith with event-driven processing. It is intentionally easier to run and understand than a large microservices deployment.

## 2. Technology versions

| Technology | Version |
|---|---|
| Java | 17 |
| Spring Boot | 4.1.2 |
| Gradle | 9.1.0 |
| Spring Security | Managed by Spring Boot |
| Spring Data Redis | Managed by Spring Boot |
| Spring Kafka | Managed by Spring Boot |
| PostgreSQL | 17 |
| Redis | 8 |
| Apache Kafka | 4.1.2 |
| JWT library | JJWT 0.12.6 |

## 3. Prerequisites

For the Docker-based setup:

- Docker Desktop with Docker Compose
- At least 4 GB RAM available for the containers
- Ports 5432, 6379, 8080 and 9094 available

For running directly from IntelliJ:

- JDK 17
- Gradle 9.1.0 installed locally (this ZIP does not include the Gradle wrapper JAR/scripts)
- PostgreSQL, Redis and Kafka running locally

## 4. Run the complete project with Docker

From the project root:

### Windows PowerShell

```powershell
Copy-Item .env.example .env
docker compose up --build -d
docker compose ps
docker compose logs -f api
```

### macOS / Linux

```bash
cp .env.example .env
docker compose up --build -d
docker compose ps
docker compose logs -f api
```

Wait for the API to start. Check:

```text
GET http://localhost:8080/actuator/health
```

Expected response:

```json
{
  "status": "UP"
}
```

Stop the services:

```bash
docker compose down
```

Remove containers and their persistent development data:

```bash
docker compose down -v
```

**Warning:** `docker compose down -v` deletes the local PostgreSQL, Redis and Kafka volumes.

## 5. Run from IntelliJ IDEA

1. Extract the ZIP.
2. Open the `loan-management-platform` folder in IntelliJ IDEA.
3. Select JDK 17 under **File → Project Structure → Project SDK**.
4. Open `build.gradle` and load the project as a Gradle project.
5. Ensure Gradle uses JDK 17 or a compatible JDK.
6. Start PostgreSQL, Redis and Kafka locally, or start only those services using Docker Compose.
7. Configure the environment variables shown in `.env.example`.
8. Run `LoanPlatformApplication`.

For a local Gradle installation (the Docker build does not require Gradle on your host):

```bash
gradle test
gradle bootRun
```

The Docker image builds the application using the Gradle 9.1.0 image.

## 6. API endpoints

### Authentication

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/v1/auth/register` | Public |
| POST | `/api/v1/auth/login` | Public |
| POST | `/api/v1/auth/refresh` | Public, refresh token required |
| POST | `/api/v1/auth/logout` | Authenticated |

### Customer loan APIs

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/v1/loans` | CUSTOMER |
| GET | `/api/v1/loans` | CUSTOMER |
| GET | `/api/v1/loans/{loanId}` | Owner only |

### Administrator loan APIs

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/v1/admin/loans` | ADMIN |
| GET | `/api/v1/admin/loans/{loanId}` | ADMIN |
| PATCH | `/api/v1/admin/loans/{loanId}/status` | ADMIN |
| GET | `/api/v1/admin/loans/{loanId}/events` | ADMIN |

### Monitoring

| Method | Endpoint | Access |
|---|---|---|
| GET | `/actuator/health` | Public |
| GET | `/actuator/info` | Public |

Other actuator endpoints are not exposed over HTTP.

## 7. Test the APIs

### Step 1: Register a customer

```http
POST http://localhost:8080/api/v1/auth/register
Content-Type: application/json

{
  "fullName": "Demo Customer",
  "email": "customer@example.com",
  "password": "StrongPass!12345"
}
```

The registration endpoint always creates a `CUSTOMER`. A public request cannot create an administrator.

Password policy:

- Minimum 12 characters
- At least one uppercase letter
- At least one lowercase letter
- At least one number
- At least one special character

### Step 2: Login

```http
POST http://localhost:8080/api/v1/auth/login
Content-Type: application/json

{
  "email": "customer@example.com",
  "password": "StrongPass!12345"
}
```

The response contains:

- `accessToken` — short-lived JWT
- `refreshToken` — opaque, random refresh token
- `tokenType` — Bearer
- `expiresInSeconds` — access-token lifetime

Use the access token in the Authorization header:

```http
Authorization: Bearer YOUR_ACCESS_TOKEN
```

### Step 3: Submit a loan application

```http
POST http://localhost:8080/api/v1/loans
Authorization: Bearer YOUR_ACCESS_TOKEN
Content-Type: application/json

{
  "amount": 250000.00,
  "termMonths": 36,
  "purpose": "Home renovation"
}
```

### Step 4: Get the customer's loans

```http
GET http://localhost:8080/api/v1/loans
Authorization: Bearer YOUR_ACCESS_TOKEN
```

A customer can only retrieve their own loan applications. An attempt to retrieve another customer's loan by ID returns `404`.

### Step 5: Login as administrator

The optional bootstrap administrator is created at application startup only if both `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` are configured.

The example `.env` uses:

```json
{
  "email": "admin@example.com",
  "password": "Admin!ChangeMe12345"
}
```

Change these values before using the project outside local development.

### Step 6: Review and update a loan

Login as the administrator, then:

```http
GET http://localhost:8080/api/v1/admin/loans
Authorization: Bearer ADMIN_ACCESS_TOKEN
```

Update a loan:

```http
PATCH http://localhost:8080/api/v1/admin/loans/LOAN_UUID/status
Authorization: Bearer ADMIN_ACCESS_TOKEN
Content-Type: application/json

{
  "status": "UNDER_REVIEW"
}
```

Allowed state transitions:

```text
PENDING ───────► UNDER_REVIEW ───────► APPROVED
   │                    │
   └──────► REJECTED ◄──┘
```

Approved and rejected loans are terminal in this sample workflow.

## 8. How Redis is used

Redis is not just added as a dependency. It has real responsibilities:

1. **API rate limiting:** 120 requests per minute per client IP.
2. **Login brute-force protection:** 5 failed login attempts per client IP within a 15-minute window.
3. **Refresh-token storage:** refresh tokens are stored by SHA-256 hash, not in plaintext.
4. **Refresh-token rotation:** the old refresh token is atomically consumed when a new pair is issued.
5. **JWT logout/revocation:** revoked access-token IDs remain in Redis until the JWT expires.
6. **Loan-detail caching:** authorized loan-detail responses are cached for five minutes using customer-scoped or admin-scoped keys.

The rate-limit filter fails closed if Redis is unavailable rather than silently bypassing rate limiting.

## 9. How Kafka is used

The project uses the **Transactional Outbox Pattern**.

When a loan is created or its status changes:

1. The loan record is saved.
2. The corresponding outbox record is saved in the same PostgreSQL transaction.
3. The scheduled outbox publisher reads unpublished events.
4. It publishes events to `loan.events.v1`.
5. The Kafka consumer receives the event.
6. The consumer stores an audit record in PostgreSQL.
7. An administrator can inspect the latest 100 events for a loan using `/api/v1/admin/loans/{loanId}/events`.

The consumer uses Spring Kafka's Jackson 3 JSON serializer/deserializer and the event UUID as the audit primary key, making repeated delivery idempotent.

The publisher marks an outbox event as published only after Kafka acknowledges it. If the process crashes after Kafka accepts an event but before the database transaction commits, the event can be delivered again; the consumer's event-ID check protects the audit table from duplicate records.

For a multi-instance production deployment, add operational monitoring and a dedicated outbox-dispatch strategy with appropriate locking, retry and dead-letter policies.

## 10. Security features

| Security feature | Implementation |
|---|---|
| Password storage | BCrypt with strength 12 |
| Authentication | Signed JWT access tokens |
| Token expiry | 15 minutes |
| Refresh token | Random opaque token, 7 days |
| Refresh rotation | Old token atomically consumed |
| Logout | Access-token revocation in Redis |
| Authorization | CUSTOMER / ADMIN roles |
| Data isolation | Customer can access only their own loans |
| Brute-force protection | Redis login-attempt counter |
| API throttling | Redis request counter |
| Input validation | Jakarta Bean Validation |
| SQL injection protection | JPA parameter binding |
| Security headers | CSP, frame denial, HSTS |
| CORS | Configurable allow-list |
| CSRF | Disabled for stateless bearer-token API |
| Error handling | Generic production error responses |
| Database migrations | Flyway |
| Optimistic locking | JPA `@Version` on loan records |
| Audit trail | Kafka-driven audit event table |
| Secrets | Environment variables, not committed credentials |

## 11. Important production hardening

This is a strong learning/reference project, not a claim that a sample configuration is automatically production-certified.

Before production deployment:

- Terminate HTTPS at a trusted ingress or reverse proxy.
- Generate a unique, high-entropy JWT signing key and keep it in a secrets manager.
- Replace all `.env.example` credentials.
- Enable TLS and authentication for Kafka and Redis.
- Restrict database, Redis and Kafka network access.
- Configure trusted proxy IP handling before using forwarded client-IP headers.
- Add centralized logs, metrics, tracing and alerting.
- Add database backups, retention policies and disaster recovery.
- Review data privacy, KYC document storage, consent and audit-retention requirements.
- Add integration tests against real PostgreSQL, Redis and Kafka using Testcontainers before release.

## 12. Suggested learning order

1. Understand the project structure and REST API flow.
2. Understand Spring Security, BCrypt and JWT.
3. Implement refresh-token rotation and logout.
4. Understand Redis counters and caching.
5. Understand Kafka producer and consumer.
6. Trace the Transactional Outbox Pattern.
7. Run the application using Docker Compose.
8. Write integration tests and inspect logs.

The `requests.http` file in the project contains ready-to-use API requests.
