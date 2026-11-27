# SCMS — Student Course Management System

A layered **Spring Boot 4** REST API (with a lightweight built-in web UI) for managing student accounts, profiles, course catalogs, and course enrollments — secured with **stateless JWT authentication**, **role-based access control**, and **object-level ownership enforcement**.

> **Live Demo:** https://<your-render-app>.onrender.com  
> *(Hosted on Render's free tier + Neon PostgreSQL — first request after 15 minutes of inactivity may take ~45 seconds to wake up.)*

---

## Key Features

- **Authentication & Security:** User registration (`BCrypt` password hashing), stateless **JWT (`HS256`)** login, role-based access (`STUDENT` vs `ADMIN`), and ownership checks (`CurrentUserService`) to prevent unauthorized cross-user access (BOLA/IDOR).
- **Course Management:** Case-normalized course codes, input validation, and capacity protection (blocks reducing capacity below currently `ACTIVE` enrollments).
- **Enrollment Lifecycle:** Validates student/course existence, prevents duplicate active enrollments, enforces capacity limits, supports **soft-drop** (`ACTIVE` → `DROPPED`) to preserve history, and reactivates dropped rows cleanly on re-enrollment.
- **Clean Error Handling & DTOs:** Never exposes `passwordHash`; returns structured JSON errors (`400`, `401`, `403`, `404`, `409`) via `@RestControllerAdvice`.
- **Built-in Web Portal:** Lightweight HTML/CSS/Vanilla JS client served from `src/main/resources/static/` for testing Student and Admin flows directly in the browser.

---

## Tech Stack

- **Language & Framework:** Java 25, Spring Boot 4.2.0 (`webmvc`, `data-jpa`, `validation`, `security`)
- **Security & Auth:** Spring Security, JJWT (`0.13.0` with `jjwt-gson`), BCrypt
- **Database:** PostgreSQL (local PostgreSQL 19 / cloud Neon serverless PostgreSQL)
- **Testing:** JUnit 5, Mockito, Spring `MockMvc` (20 automated unit & integration tests)
- **Deployment:** Multi-stage Docker (`maven:3.9-eclipse-temurin-25` → `eclipse-temurin:25-jre`) on Render

---

## Architecture & Project Structure

```text
Controller (REST + DTOs + @Valid)
    ↓
Service (Business Rules + @Transactional + Ownership Checks)
    ↓
Repository (Spring Data JPA)
    ↓
PostgreSQL Database (users, students, courses, enrollments)
```

```text
src/main/java/scms/
├── config/       # SecurityConfig, JwtAuthenticationFilter
├── controller/   # AuthController, UserController, StudentController, CourseController, EnrollmentController
├── dto/          # Request & Response DTOs with Jakarta Bean Validation
├── entity/       # User, Student, Course, Enrollment, Role, EnrollmentStatus
├── exception/    # Custom exceptions, ErrorResponse, GlobalExceptionHandler
├── repository/   # Spring Data JPA repositories
└── service/      # Business logic, JwtService, CustomUserDetailsService, CurrentUserService
```

---

## Environment Variables

Configure these variables locally or in your cloud host (`application.properties` falls back to local PostgreSQL defaults when cloud variables are omitted):

| Variable | Required | Default (if unset) | Description |
|----------|----------|--------------------|-------------|
| `SCMS_DB_PASSWORD` | Yes | — | Database password |
| `SCMS_JWT_SECRET` | Yes | — | Secret key for signing JWTs (at least **32 characters**) |
| `SCMS_DB_URL` | Cloud only | `jdbc:postgresql://localhost:5432/scms_db` | JDBC PostgreSQL connection URL |
| `SCMS_DB_USERNAME` | Cloud only | `postgres` | Database username |
| `PORT` | Cloud only | `8080` | HTTP server port |
| `SCMS_SHOW_SQL` | Optional | `true` | Set to `false` in production logs |

---

## Running Locally

1. Create a PostgreSQL database named `scms_db`.
2. Set `SCMS_DB_PASSWORD` and `SCMS_JWT_SECRET` in your environment variables.
3. Run the automated test suite (**20 tests**: 13 Mockito unit tests + 7 Spring Boot / `MockMvc` tests):
   ```powershell
   mvn test
   ```
4. Start the application:
   ```powershell
   mvn spring-boot:run
   ```
5. Open `http://localhost:8080/` in your browser.

---

## Cloud Deployment (Docker + Render + Neon)

This repository includes a multi-stage `Dockerfile` (tuned with `-Xmx350m` for 512 MB free-tier containers) and `docker-settings.xml` (using Google's Asia Maven Central mirror to prevent shared-IP `429` rate limits).

- **Neon JDBC URL note:** Use Neon's `-pooler` host with `?sslmode=require` and omit `channel_binding=require` (unsupported by `pgJDBC`):
  ```text
  jdbc:postgresql://<neon-pooler-host>/<db-name>?sslmode=require
  ```
- **Creating an Admin user:** Public sign-up (`POST /api/users`) always assigns `STUDENT`. After registering an account, promote it in PostgreSQL/Neon SQL Editor and sign in again to obtain an `ADMIN` JWT:
  ```sql
  UPDATE users SET role = 'ADMIN' WHERE email = 'admin@example.com';
  ```

---

## API Endpoints

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `POST` | `/api/auth/login` | Public | Verify credentials and return JWT + user details |
| `POST` | `/api/users` | Public | Register a new `STUDENT` account |
| `GET` | `/api/users/{id}` | Owner or `ADMIN` | Get user summary by ID |
| `POST` | `/api/students` | Owner or `ADMIN` | Create a student profile |
| `GET` | `/api/students` | `ADMIN` | List all student profiles |
| `GET` | `/api/students/{id}` | Owner or `ADMIN` | Get student profile by student ID |
| `GET` | `/api/students/user/{userId}` | Owner or `ADMIN` | Get student profile by user ID |
| `PUT` | `/api/students/{id}` | Owner or `ADMIN` | Update student profile |
| `GET` | `/api/courses` | Public | List all courses |
| `GET` | `/api/courses/{id}` | Public | Get course by ID |
| `GET` | `/api/courses/code/{courseCode}` | Public | Get course by course code |
| `POST` | `/api/courses` | `ADMIN` | Create a new course |
| `PUT` | `/api/courses/{id}` | `ADMIN` | Update course (blocks shrinking below active enrollments) |
| `POST` | `/api/enrollments` | Owner or `ADMIN` | Enroll student (or reactivate `DROPPED` row) |
| `GET` | `/api/enrollments/{id}` | Owner or `ADMIN` | Get enrollment by ID |
| `GET` | `/api/enrollments/student/{studentId}` | Owner or `ADMIN` | Get all enrollments for a student |
| `GET` | `/api/enrollments/course/{courseId}` | `ADMIN` | Get course enrollment roster |
| `PATCH` | `/api/enrollments/{id}/drop` | Owner or `ADMIN` | Soft-drop an active enrollment |