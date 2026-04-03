# Finance Dashboard Backend

This project is a fully functional Finance Dashboard Backend designed for a case-study assignment evaluating backend development skills. It was built with a strong focus on correctness, maintainability, and clean code architecture.

## Overview
The application handles the management of financial records (Income/Expenses) and surfaces aggregated Key Performance Indicators (KPIs) through a clean set of REST APIs. It enforces a concrete Role-Based Access Control (RBAC) model.
We implement state-of-the-art authentication mechanisms with stateless JWT Tokens while utilizing an embedded **H2 Database** for zero-configuration testing.

### Key Features Implemented:
*   **User & Role Management**: Endpoint implementations for user registration, user lists, role assignments, and active/inactive status toggling.
*   **Financial Records**: CRUD operations.
*   **Filtering**: Stream-based filters supporting category matching, type checking, and Date bounds filters.
*   **Dashboard Summaries**: Aggregated endpoint for high-level numbers, category breakdowns, configurable 'recent activity' limit, plus monthly/weekly income-expense trends.
*   **Role-Based Access Control**: Granular access based on Viewer, Analyst, and Admin roles.
*   **Validation**: Extensive input validation using `jakarta.validation` annotations mapping to standard 400 Bad Request statuses with clear messages via our `GlobalExceptionHandler`.
*   **API Documentation**: Complete Swagger UI.

## Getting Started

### Prerequisites
*   Java 21
*   Maven Wrapper (Included inside the repository)

### Running the Application

1. Open your terminal in the root directory where `pom.xml` limits.
2. Clean and compile the application:
   ```bash
   .\mvnw clean install -DskipTests
   ```
3. Run the application:
   ```bash
   .\mvnw spring-boot:run
   ```
4. Access the API Documentation:
   http://localhost:8080/swagger-ui.html

## Implementation Details

### Architecture & Pattern
- **MVC Pattern**: Logically divided into Controllers, Services, Repositories, and Models.
- **DTOs**: Complete separation of internal `Entity` objects and `Data Transfer Objects (DTOs)`.
- **Global Exception Handling**: Returns structural JSON when accessing forbidden endpoints or supplying bad request DTO arguments.

### Access Control & Security
- **Stateless JWT**: All routes (except `/api/auth/register`, `/api/auth/login`, and `/swagger-ui`) are secured behind a custom JWT authentication filter.
- **Roles**:
  - `VIEWER`: Read-only access to `/api/dashboard/summary`.
  - `ANALYST`: Access to `/api/dashboard/summary` and `/api/records`. Can view data but cannot mutate.
  - `ADMIN`: Fully capable of mutating data (`POST`, `PUT`, `DELETE`) and controlling active statuses / user roles.

### Assumptions
*   **Data Size & Filtering**: Because this is a demonstration assignment, filtering is implemented via Java Streams rather than creating dynamic JPA queries/specifications for reduced complexity.
*   **Deletion Model**: Record deletion performs a "Hard Delete" from the database, while user deactivation uses the `enabled` boolean flag without deleting the core identity.

## RBAC Verification (curl / Postman)
Use this to quickly verify the expected permissions for `VIEWER`, `ANALYST`, and `ADMIN`.

### 1) Start the server
Run the app as described above (default: `http://localhost:8080`).

### 2) Register 3 users (captures JWT tokens)
Each register call returns a JSON body like: `{"token":"<JWT>"}`.

Admin (default seeded user):
Use this seeded account (you can change the username/password in the code if needed):
- username: `admin`
- password: `adminpass`

Get `ADMIN_TOKEN` by logging in:
```bash
curl -s -X POST "http://localhost:8080/api/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"admin\",\"password\":\"adminpass\"}"
```

Analyst:
```bash
curl -s -X POST "http://localhost:8080/api/auth/register" \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"analyst1\",\"password\":\"analystpass\"}"
```

Viewer:
```bash
curl -s -X POST "http://localhost:8080/api/auth/register" \
  -H "Content-Type: application/json" \
  -d "{\"username\":\"viewer1\",\"password\":\"viewerpass\",\"role\":\"VIEWER\"}"
```

Save the returned tokens as:
`ADMIN_TOKEN`, `ANALYST_TOKEN`, `VIEWER_TOKEN`.

Promote `analyst1` to `ANALYST` (admins only):
```bash
curl -s -X GET "http://localhost:8080/api/users" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```
Then use the returned `id` and call:
```bash
curl -i -X PUT "http://localhost:8080/api/users/<ANALYST_ID>/role?role=ANALYST" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

### 3) Permission checks (expected HTTP status codes)

Viewer can read dashboard summary (200):
```bash
curl -i "http://localhost:8080/api/dashboard/summary" \
  -H "Authorization: Bearer $VIEWER_TOKEN"
```

Analyst can read records (200; returns `[]` if no records yet):
```bash
curl -i "http://localhost:8080/api/records" \
  -H "Authorization: Bearer $ANALYST_TOKEN"
```

Viewer cannot create records (403):
```bash
curl -i -X POST "http://localhost:8080/api/records" \
  -H "Authorization: Bearer $VIEWER_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"amount\":1000.00,\"type\":\"INCOME\",\"category\":\"Salary\",\"date\":\"2026-04-03\",\"notes\":\"test\"}"
```

Analyst cannot create records (403):
```bash
curl -i -X POST "http://localhost:8080/api/records" \
  -H "Authorization: Bearer $ANALYST_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"amount\":1000.00,\"type\":\"INCOME\",\"category\":\"Salary\",\"date\":\"2026-04-03\",\"notes\":\"test\"}"
```

Admin can create records (200):
```bash
curl -i -X POST "http://localhost:8080/api/records" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"amount\":1000.00,\"type\":\"INCOME\",\"category\":\"Salary\",\"date\":\"2026-04-03\",\"notes\":\"test\"}"
```

### 4) Inactivate a user and verify token is blocked
1) List users (Admin only):
```bash
curl -i "http://localhost:8080/api/users" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```
2) Find `analyst1`’s `id` and toggle:
```bash
curl -i -X PUT "http://localhost:8080/api/users/<ANALYST_ID>/toggle-status" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```
3) Call dashboard with the old analyst token (should be 403):
```bash
curl -i "http://localhost:8080/api/dashboard/summary" \
  -H "Authorization: Bearer $ANALYST_TOKEN"
```
