# M5 Day 3 API handoff

Status: frontend contract proposal for M1. At the inspected commit, Institution and
Application backend controllers are not present. These are integration expectations,
not a claim that the server endpoints exist. No demo data or fake persistence runs
in the application. Missing endpoints show recoverable error states.

Every call uses the existing authenticated Axios client and ApiResponse wrapper:
`{ "success": true, "message": "Success", "data": ..., "timestamp": "..." }`.
Return 400 with field errors in `data`, 401 for invalid sessions, 403 for forbidden
access and 404 for missing records. The backend must enforce ownership and roles.

## Institution profile

Follows the existing shared contract: GET/POST `/api/institutions` and
GET/PUT `/api/institutions/{id}`. GET list must return **all authorized records as
an array** in `data`. The frontend sends only name, aicteCode, state, city and email.
Create/update return the saved institution object including its positive id.
Name/code/state/city are trimmed; email is trimmed and lowercased.

Client limits: name 180, code 50, state/city 80, email 180 characters, all required.
Confirm these with M1's DTO implementation; server validation remains authoritative.

## Proposed Application contract (confirm with M1)

- GET `/api/applications`: `data` is an array of all applications the user may see.
- POST `/api/applications`: creates a draft and returns the saved application.
- GET `/api/applications/{id}`: returns one authorized application.

Create request:

```json
{
  "title": "Approval renewal",
  "institutionId": "7",
  "academicYear": "2026-2027",
  "description": "Optional review context"
}
```

Response record:

```json
{
  "id": 12,
  "title": "Approval renewal",
  "institutionId": 7,
  "institutionName": "Example Institute of Technology",
  "academicYear": "2026-2027",
  "description": "Optional review context",
  "status": "DRAFT",
  "createdAt": "2026-12-21T10:00:00Z",
  "updatedAt": "2026-12-21T10:00:00Z"
}
```

IDs are positive integer strings or safe JSON integers. The client sends
institutionId as a numeric string to avoid losing integer precision. Align this
representation with M1's DTO. Create requests never include status, userId or id:
the server determines ownership and the initial DRAFT status.

Title is required (max 160), institutionId must match an available institution,
academicYear is consecutive YYYY-YYYY, description is optional (max 1000).
Expected statuses: DRAFT, SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED. Unknown
statuses remain visible with a neutral badge; the client does not mutate status.

Search, status filtering and pagination are client-side over the complete array.
Search includes title, institution name/id, application id and academic year.
URL keys are q, status and page. Spring Page or partial result objects are rejected
rather than silently hiding records. Before moving to server pagination, agree on
query names, page metadata, filtering behavior and update the adapter/tests together.

The detail screen provides metadata and clearly pending document/extraction/review
sections. No upload, OCR, submit/reviewer workflow or verification action is added
to M5's Day 3 scope.
