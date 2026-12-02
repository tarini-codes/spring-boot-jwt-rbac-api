# Spring Boot JWT RBAC API

[![CI](https://github.com/tarini-codes/spring-boot-jwt-rbac-api/actions/workflows/ci.yml/badge.svg)](https://github.com/tarini-codes/spring-boot-jwt-rbac-api/actions/workflows/ci.yml)

A secure REST API built with **Spring Boot 4** and **Java 21**, featuring JWT authentication, role-based access control (RBAC), input validation and brute-force protection.

I started this as a basic login/register demo and improved it step by step into a security-focused backend. Every feature below is running in the live deployment.

🔗 **Live demo:** https://spring-boot-login-demo.onrender.com
📘 **API docs (Swagger UI):** https://spring-boot-login-demo.onrender.com/swagger-ui/index.html

> **Note:** The app is hosted on a free tier. If it has been idle, the first request can take 1-2 minutes while the server wakes up. Please wait for the page to load.

## Features

- **Password security:** passwords are hashed with BCrypt and never stored in plain text
- **JWT authentication:** stateless signed tokens (valid for 1 hour), no server-side sessions
- **Role-based access control:** `USER` and `ADMIN` roles; the role is always assigned by the server, so a user can never make themselves an admin
- **Input validation:** username 3-20 characters (letters, numbers, underscore), password 8-72 characters, with clear error messages
- **Safe login errors:** a wrong username and a wrong password return the same message, so attackers cannot find out which usernames exist
- **Brute-force protection:** 5 failed logins lock the account for 5 minutes (thread-safe, clears automatically)
- **Clean error handling:** a global exception handler returns consistent JSON errors (400, 401, 403, 404, 405, 409, 415, 423, 500) and never exposes stack traces
- **Externalized secrets:** database credentials and the JWT secret come from environment variables, not from source code
- **Swagger UI** with an "Authorize" button, so protected endpoints can be tested with a JWT directly in the browser

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4 |
| Security | Spring Security, JJWT |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL (Neon, cloud-hosted) |
| API Docs | springdoc-openapi (Swagger UI) |
| Deployment | Docker on Render |
| Build tool | Maven |

## API Endpoints

| Method | Endpoint | Access | Success | Error cases |
|---|---|---|---|---|
| POST | `/api/register` | Public | 201 Created | 409 username taken, 400 validation error |
| POST | `/api/login` | Public | 200 OK (returns JWT) | 401 invalid username or password, 423 account locked, 400 validation error |
| GET | `/api/profile` | Logged-in users | 200 OK | 401 not authenticated |
| GET | `/api/admin/dashboard` | ADMIN only | 200 OK | 401 not authenticated, 403 insufficient role |

## Try It in 1 Minute

1. Open the [Swagger UI](https://spring-boot-login-demo.onrender.com/swagger-ui/index.html)
2. Use **POST /api/register** to create a user
3. Use **POST /api/login** and copy the `token` from the response
4. Click **Authorize** (top right), paste the token and confirm
5. Call **GET /api/profile** to see the protected endpoint work
6. Call **GET /api/admin/dashboard** and you will get `403`, because a normal user does not have the ADMIN role

## How It Works

```
Request → Spring Security Filter Chain (with JwtFilter) → Controller
                                                              ↓
                                                    GlobalExceptionHandler
                                                              ↓
                                                      Clean JSON response
```

- **JwtFilter** reads the `Authorization: Bearer <token>` header, validates the token and sets the user and role in the security context.
- **SecurityConfig** decides which endpoints are public, which need login and which need the ADMIN role. It also keeps sessions stateless.
- **JwtUtil** creates and parses signed tokens.
- **LoginAttemptService** counts failed logins per username and locks the account temporarily after 5 failures.
- **GlobalExceptionHandler** turns errors into consistent, client-safe JSON responses.

## Project Structure

```
src/main/java/com/example/logindemo/
├── config/        Security, JWT, lockout, OpenAPI, exception handling
├── controller/    REST endpoints (AuthController)
├── model/         Users entity, request DTOs with validation
└── repository/    Spring Data JPA repository
```

## Security Design Notes

- **No secrets in the repository.** Database URL, username, password and `JWT_SECRET` are injected through environment variables (a git-ignored `application-local.properties` locally, and Render's environment settings in production).
- **No privilege escalation.** The role is always set to `USER` on the server during registration, whatever the client sends.
- **No username enumeration.** Login failures always return the same generic message.
- **Production-safe settings.** SQL logging is off and stack traces are never included in error responses.

## Running Locally

1. Clone the repository:
   ```bash
   git clone https://github.com/tarini-codes/spring-boot-jwt-rbac-api.git
   ```
2. Create `src/main/resources/application-local.properties` (git-ignored) with:
   ```
   DB_URL=<your-postgres-jdbc-url>
   DB_USERNAME=<your-db-username>
   DB_PASSWORD=<your-db-password>
   JWT_SECRET=<a-random-string-of-at-least-32-characters>
   ```
3. Run the app:
   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
   ```
4. Open http://localhost:8080/swagger-ui/index.html

## Running with Docker

1. Build the image:

   ```
   docker build -t spring-boot-jwt-rbac-api .
   ```

2. Run the container with your environment variables:

   ```
   docker run -p 8080:8080 \
     -e DB_URL=<your-postgres-jdbc-url> \
     -e DB_USERNAME=<your-db-username> \
     -e DB_PASSWORD=<your-db-password> \
     -e JWT_SECRET=<a-random-string-of-at-least-32-characters> \
     spring-boot-jwt-rbac-api
   ```

3. Open [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

## Running Tests

The project includes unit tests for `AuthController` (JUnit 5 and Mockito). They cover:

- Registration: success (201) and duplicate username (409)
- Registration always assigns the `USER` role, whatever the client sends
- Login: success with JWT (200), wrong password (401) and locked account (423)

Run them with:

```
./mvnw test -Dtest=AuthControllerTest
```

On Windows (PowerShell), use `.\mvnw test -Dtest=AuthControllerTest`.

## Known Limitations and Next Steps

This is a learning project, and I am improving it step by step. Things I plan to add next:

- - More tests: integration tests for the full API flow, plus tests for the JWT filter and the login lockout service
- Persistent / distributed login lockout (currently in memory, so it resets when the server restarts)
- Database migrations with Flyway
- Refresh tokens and logout

## What I Learned

I built this in stages: password hashing → Spring Security → JWT → role-based access → input validation → secrets management → brute-force protection → API documentation → deployment. Each stage was tested locally and then on the live cloud deployment.


## Screenshots

### API Documentation (Swagger UI)
Swagger UI with the JWT **Authorize** button:

![Swagger UI Overview](screenshots/swagger-overview.png)

### Register
**Successful registration (201 Created)**

![Register Success](screenshots/register-success.png)

**Duplicate username (409 Conflict)**

![Register Duplicate](screenshots/register-duplicate.png)

**Validation error: password too short (400 Bad Request)**

![Register Validation](screenshots/register-validation.png)

### Login
**Successful login with JWT token (200 OK)**

![Login Success](screenshots/login-success.png)

**Invalid username or password (401 Unauthorized)**

![Login Invalid](screenshots/login-invalid.png)

**Account locked after 5 failed attempts (423 Locked)**

![Login Locked](screenshots/login-locked.png)

### Protected Routes
**Profile without authentication (401 Unauthorized)**

![Profile Unauthorized](screenshots/profile-unauthorized.png)

**Profile with a valid token (200 OK)**

![Profile Success](screenshots/profile-success.png)

**Admin dashboard with a normal USER token (403 Forbidden)**

![Admin Forbidden](screenshots/admin-forbidden.png)
