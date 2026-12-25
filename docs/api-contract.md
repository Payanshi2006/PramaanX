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


## M5 Day 4: audit, notifications, summary and application upload

All endpoints below require Bearer authentication and use `ApiResponse<T>`.

| Method | Path | Data |
| --- | --- | --- |
| GET | `/api/audit/{applicationId}?page=0&size=20` | ActivityPage of audit entries |
| GET | `/api/notifications?page=0&size=20` | `{notifications: ActivityPage, unreadCount}` for the current user |
| POST | `/api/notifications/read` | Body `{ids:[1,2]}`; result `{unreadCount}` |
| GET | `/api/dashboard/summary` | applications, documents, unreadNotifications, applicationStatusCounts, documentStatusCounts |
| GET | `/api/document-types` | Active type options: code, name, allowedMimeTypes, maxSizeBytes |
| GET | `/api/applications/{applicationId}/documents` | Existing M2 list, now also checks application access |
| POST | `/api/applications/{applicationId}/documents` | Multipart file + documentTypeCode; returns M2 DocumentResponseDto |

ActivityPage is `{content:[],page:0,size:20,totalElements:0,hasNext:false}`.
Pages are zero-based; size is 1-100. Read batches contain 1-100 positive IDs.
Duplicate IDs are deduplicated. Missing/foreign notification IDs reject the entire
batch with 403 before any row is modified. Reading twice preserves the first readAt.

Audit entries contain id, applicationId, actorUserId, actorName, action, summary,
createdAt, newest first with ID tie-breaking. Audit writes are backend-only and
use the authenticated server user. There is no public audit-create/update/delete
endpoint. ORM audit records are immutable; this is not a claim of DB-level tamper protection.

Application access for these M5 endpoints: ADMIN/OFFICER may read all applications;
other active users must be the creator or a UserInstitution member. Dashboard
application counts use that same scope. Document counts and lists additionally
follow M2's policy: reviewers see all within scope, other users see their uploads.
Notification counts always refer only to the recipient, including for reviewers.

The new nested upload route calls M2's existing validator/storage/versioning service,
but resolves uploadedBy and institutionId on the server. The client never submits
those identities. Replacement additionally checks existing document access.
Successful upload creates DOCUMENT_UPLOADED or DOCUMENT_REPLACED audit activity
and a completion notification for the actor in the same DB transaction. A rollback
callback removes the new stored file if later DB work fails. File contents, tokens
and extracted text are not copied into audit or notification messages.

This phase records uploads through the new nested route only. Legacy M2 endpoints
remain for compatibility; other modules should call AuditService in their own
authenticated workflows in later phases. Earlier operations are not backfilled.
No default document types are invented or seeded: configure active types before upload.


## M5 Day 5 saved extraction review

GET `/api/applications/{applicationId}/extractions` returns an ApiResponse array of
`{document:DocumentResponseDto, extraction:ExtractedDataResponse|null, currentVersion:boolean}`.
It uses the M5 application access check plus M2 document visibility policy. Reading
does not run OCR, save text or fabricate fields. `currentVersion` requires a matching
saved DocumentVersion ID; missing/old matches are not current.

The frontend uses existing POST `/api/documents/{id}/extract`, authenticated GET
`/api/documents/{id}/download`, GET `/api/verification/{id}/history` and multipart
POST `/api/verification/{id}/upload` (applicationId + stored file). No identity or QR
test override is supplied by the UI. Compliance integration still awaits M4's
`GET /api/compliance/{applicationId}` result endpoint; see the Day 5 walkthrough.
Application tabs use `tab`, document selection uses `doc`, audit pagination uses
`auditPage`; these client query keys do not modify backend authorization.
