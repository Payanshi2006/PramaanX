# Compliance Evaluation API (M4, Days 4–6)

Roles: ADMIN, OFFICER. Responses use the shared `ApiResponse` envelope.

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/compliance/{applicationId}/evaluate` | Run the rules against supplied snapshots and save results |
| `POST` | `/api/compliance/{applicationId}/run` | Run rules against the application's uploaded documents |
| `GET` | `/api/compliance/{applicationId}?status=` | Saved checklist (optional status filter) and overall summary score |
| `GET` | `/api/compliance/{applicationId}/summary` | Summary counts only |
| `POST` | `/api/compliance/{applicationId}/results/{resultId}/override` | Override a `MANUAL_REVIEW_REQUIRED` (or previously overridden) item |

## Manual Override Rules (Day 6)

- Request body: `{ "status": "COMPLIANT", "comment": "10–500 character justification" }`.
- `comment` is required (10–500 chars after trimming).
- `PENDING` is not allowed as an override target.
- Original automated `reason` is preserved alongside `overrideComment`, `overriddenBy`, and `overriddenAt`.
- Every override records an audit entry with action `COMPLIANCE_OVERRIDDEN`.

## Expiry-Soon Warning Rule (Day 6)

- Documents expiring within 30 days (including today) remain `COMPLIANT` while valid,
  with a `WARNING: ... expires soon ...` reason highlighted in the Compliance UI.

```json
{
  "category": "EOA",
  "documents": [
    { "documentId": 11, "documentType": "AFFIDAVIT", "expiryDate": null, "expiryExpected": false },
    { "documentId": 12, "documentType": "NOC", "expiryDate": "2026-01-31", "expiryExpected": true }
  ]
}
```

Score is compliant rules divided by applicable rules. Results are advisory.
