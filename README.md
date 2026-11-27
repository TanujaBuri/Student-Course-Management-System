# SCMS — Student Course Management System

A layered Spring Boot REST API (with a lightweight built-in web UI) for managing student accounts, profiles, course catalogs, and enrollments with JWT authentication and ownership-based access control.

## Tech Stack

- **Java 25** & **Spring Boot 4.2.0**
- **Spring Data JPA / Hibernate** + **PostgreSQL 19**
- **Spring Security** + **JJWT (`0.13.0` with `jjwt-gson`)** + **BCrypt**
- **Jakarta Bean Validation** (`@Valid`)
- **JUnit 5**, **Mockito**, and **Spring MockMvc**
- **HTML / CSS / Vanilla JS** served from `src/main/resources/static/`

## Architecture

```text
Controller (REST + DTOs + @Valid)
    ↓
Service (Business Rules + @Transactional + Ownership Checks)
    ↓
Repository (Spring Data JPA)
    ↓
PostgreSQL Database (users, students, courses, enrollments)
```

## Prerequisites & Setup

1. Create a PostgreSQL database named `scms_db`.
2. Set the following environment variables (and restart your terminal/IDE if needed):
   - `SCMS_DB_PASSWORD` — PostgreSQL password for user `postgres`
   - `SCMS_JWT_SECRET` — A random Base64 or string key of at least **32 characters**
3. Run the automated test suite:
   ```powershell
   mvn test
   ```
4. Start the application:
   ```powershell
   mvn spring-boot:run
   ```
5. Open the web portal at `http://localhost:8080/`.

> **Creating an Admin user:** Public registration (`POST /api/users`) always assigns `STUDENT` role. To promote an account for testing admin features, update its `role` column to `'ADMIN'` in PostgreSQL.

## API Endpoints

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `POST` | `/api/auth/login` | Public | Verify credentials and return JWT |
| `POST` | `/api/users` | Public | Register a new `STUDENT` user |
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
| `PUT` | `/api/courses/{id}` | `ADMIN` | Update course (enforces active enrollment capacity) |
| `POST` | `/api/enrollments` | Owner or `ADMIN` | Enroll student (or reactivate `DROPPED` enrollment) |
| `GET` | `/api/enrollments/{id}` | Owner or `ADMIN` | Get enrollment by ID |
| `GET` | `/api/enrollments/student/{studentId}` | Owner or `ADMIN` | Get all enrollments for a student |
| `GET` | `/api/enrollments/course/{courseId}` | `ADMIN` | Get course enrollment roster |
| `PATCH` | `/api/enrollments/{id}/drop` | Owner or `ADMIN` | Soft-drop an active enrollment |