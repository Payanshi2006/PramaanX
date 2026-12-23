# AICTE SmartVerify (PramaanX) — API Contract

> **Status:** Day 1 baseline contract. Endpoints below are the **planned initial contract** for the 5-member team to implement against.

## Base URL

- **Local Backend:** `http://localhost:8080/api`
- **Frontend Env Var:** `VITE_API_BASE_URL=http://localhost:8080/api`
- **CORS Allowed Origins:** `http://localhost:5173`, `http://localhost:3000`

## Authentication

The backend uses **stateless JWT** authentication.

- Public routes: `/api/auth/**` *(except `/api/auth/me` once `JwtAuthenticationFilter` is wired and explicitly restricted)*
- Protected routes: all other `/api/**` endpoints require:
  ```http
  Authorization: Bearer <jwt_token>
  ```
- Content type for JSON requests/responses: `application/json`

## Standard Response Envelope (`ApiResponse<T>`)

Every endpoint returns the shared wrapper defined in `com.aicte.smartverify.common.dto.ApiResponse`.

### Success Example

```json
{
  "success": true,
  "message": "Success",
  "data": {},
  "timestamp": "2026-12-21T00:00:00Z"
}
```

### Error Examples

| HTTP Status | Trigger | Example `message` | `data` |
| --- | --- | --- | --- |
| `400 Bad Request` | Bean validation failure (`@Valid`) | `"Validation failed"` | `{ "fieldName": "error message" }` |
| `400 Bad Request` | Invalid argument | Error description | `null` |
| `401 Unauthorized` | Missing/invalid/expired JWT or bad credentials | `"Authentication failed"` | `null` |
| `403 Forbidden` | Insufficient role/permissions | `"Access denied"` | `null` |
| `404 Not Found` | Resource missing (`ResourceNotFoundException`) | `"Institution not found with id: '1'"` | `null` |
| `500 Internal Server Error` | Unhandled server error | `"An unexpected error occurred"` | `null` |

```json
{
  "success": false,
  "message": "Validation failed",
  "data": {
    "email": "must be a well-formed email address"
  },
  "timestamp": "2026-12-21T00:00:00Z"
}
```

---

## Initial Auth Endpoints (`/api/auth`)

### 1. Register User
- **Method & Path:** `POST /api/auth/register`
- **Auth:** Public
- **Request Body:**
  ```json
  {
    "fullName": "Jane Doe",
    "email": "jane@example.edu.in",
    "password": "StrongPassword123!",
    "role": "INSTITUTION"
  }
  ```
- **Response (`201 Created`):**
  ```json
  {
    "success": true,
    "message": "User registered successfully",
    "data": {
      "id": 1,
      "fullName": "Jane Doe",
      "email": "jane@example.edu.in",
      "role": "INSTITUTION"
    },
    "timestamp": "2026-12-21T00:00:00Z"
  }
  ```

### 2. Login
- **Method & Path:** `POST /api/auth/login`
- **Auth:** Public
- **Request Body:**
  ```json
  {
    "email": "jane@example.edu.in",
    "password": "StrongPassword123!"
  }
  ```
- **Response (`200 OK`):**
  ```json
  {
    "success": true,
    "message": "Login successful",
    "data": {
      "token": "<jwt_token>",
      "tokenType": "Bearer",
      "expiresInMs": 86400000,
      "user": {
        "id": 1,
        "fullName": "Jane Doe",
        "email": "jane@example.edu.in",
        "role": "INSTITUTION"
      }
    },
    "timestamp": "2026-12-21T00:00:00Z"
  }
  ```

### 3. Get Current User
- **Method & Path:** `GET /api/auth/me`
- **Auth:** Bearer JWT required
- **Response (`200 OK`):**
  ```json
  {
    "success": true,
    "message": "Success",
    "data": {
      "id": 1,
      "fullName": "Jane Doe",
      "email": "jane@example.edu.in",
      "role": "INSTITUTION"
    },
    "timestamp": "2026-12-21T00:00:00Z"
  }
  ```

---

## Initial Institution Endpoints (`/api/institutions`)

All endpoints under `/api/institutions` require a valid Bearer JWT.

| Method | Path | Purpose | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/institutions` | Register a new institution | `201 Created` |
| `GET` | `/api/institutions` | List institutions | `200 OK` |
| `GET` | `/api/institutions/{id}` | Get institution details by ID | `200 OK` |
| `PUT` | `/api/institutions/{id}` | Update institution details | `200 OK` |
| `DELETE` | `/api/institutions/{id}` | Delete an institution record | `200 OK` |

### Sample Request — `POST /api/institutions`

```json
{
  "name": "Example Institute of Technology",
  "aicteCode": "1-1234567890",
  "state": "Maharashtra",
  "city": "Pune",
  "email": "admin@example.edu.in"
}
```

### Sample Response — `GET /api/institutions/{id}` (`200 OK`)

```json
{
  "success": true,
  "message": "Success",
  "data": {
    "id": 1,
    "name": "Example Institute of Technology",
    "aicteCode": "1-1234567890",
    "state": "Maharashtra",
    "city": "Pune",
    "email": "admin@example.edu.in",
    "createdAt": "2026-12-21T00:00:00Z",
    "updatedAt": "2026-12-21T00:00:00Z"
  },
  "timestamp": "2026-12-21T00:00:00Z"
}
```

---

## Versioning & Changes

Update this document in the same PR whenever an endpoint path, request/response field, role requirement, or status code changes.


## Day 3 frontend integration proposal

M5's institution/application screens use the existing institution routes above.
Application endpoints and DTOs are proposed in the
[M5 Day 3 handoff](../frontend/docs/day3-api-handoff.md). Institution/Application
controllers are pending at the inspected baseline; coordinate implementation with M1.
Do not treat the proposed application request/response as an already shipped API.
