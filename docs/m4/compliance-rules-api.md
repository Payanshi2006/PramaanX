# Compliance Rules API (M4, Day 2)

Manage the configurable checklist rules used by the compliance engine.
Every response uses the shared `ApiResponse` envelope described in `docs/api-contract.md`.

Base path: `/api/compliance/rules`. All routes need `Authorization: Bearer <jwt>`.

## Endpoints

| Method | Path | Who | Success | Purpose |
|---|---|---|---|---|
| `POST` | `/api/compliance/rules` | ADMIN | `201` | Create a rule |
| `GET` | `/api/compliance/rules` | ADMIN, OFFICER | `200` | List rules, with optional filters |
| `GET` | `/api/compliance/rules/{id}` | ADMIN, OFFICER | `200` | Get one rule |
| `PUT` | `/api/compliance/rules/{id}` | ADMIN | `200` | Update a rule |
| `DELETE` | `/api/compliance/rules/{id}` | ADMIN | `200` | Deactivate a rule (see below) |

`DELETE` does not remove the row. Compliance results point at rules, so a rule is switched off
(`active: false`) and stays in the database. The call can be repeated safely.

### List filters

| Query parameter | Example | Notes |
|---|---|---|
| `category` | `EOA` | Not case-sensitive. Spaces become underscores. |
| `ruleType` | `REQUIRED_DOCUMENT` | One of `REQUIRED_DOCUMENT`, `EXPIRY_CHECK`, `MANUAL_CHECK`. Not case-sensitive. |
| `active` | `true` | `true` or `false` |

Filters left out are ignored. Results are ordered by category, then rule code.

## Request body (create and update)

```json
{
  "ruleCode": "EOA-DOC-01",
  "description": "Affidavit / undertaking is uploaded",
  "applicationCategory": "EOA",
  "ruleType": "REQUIRED_DOCUMENT",
  "requiredDocumentType": "AFFIDAVIT",
  "mandatory": true,
  "active": true
}
```

| Field | Required | Rules |
|---|---|---|
| `ruleCode` | yes | Looks like `EOA-DOC-01`: letters, dash, letters, dash, 2 or 3 digits. Saved in upper case. Unique. |
| `description` | yes | 10 to 500 characters. |
| `applicationCategory` | yes | Letters, digits and underscores, starting with a letter. Saved in upper case. |
| `ruleType` | yes | `REQUIRED_DOCUMENT`, `EXPIRY_CHECK` or `MANUAL_CHECK`. |
| `requiredDocumentType` | only for `REQUIRED_DOCUMENT` | Same format as the category, for example `NOC`. |
| `mandatory` | no | Default `true` on create. Left unchanged on update when omitted. |
| `active` | no | Default `true` on create. Left unchanged on update when omitted. |

## Success response (`201 Created`)

```json
{
  "success": true,
  "message": "Compliance rule created",
  "data": {
    "id": 1,
    "ruleCode": "EOA-DOC-01",
    "description": "Affidavit / undertaking is uploaded",
    "applicationCategory": "EOA",
    "ruleType": "REQUIRED_DOCUMENT",
    "requiredDocumentType": "AFFIDAVIT",
    "mandatory": true,
    "active": true,
    "createdAt": "2026-12-22T00:00:00Z",
    "updatedAt": "2026-12-22T00:00:00Z"
  },
  "timestamp": "2026-12-22T00:00:00Z"
}
```

## Errors

| Status | When | `message` |
|---|---|---|
| `400` | A required field is missing or too long | `Validation failed`, with `data` listing each field |
| `400` | Rule code, description, category or document type is badly formed | All problems joined with `; ` |
| `400` | Rule code already used by another rule | `Compliance rule already exists with code: EOA-DOC-01` |
| `400` | `ruleType` filter is not a known type | `Unknown rule type: BOGUS. Use REQUIRED_DOCUMENT, EXPIRY_CHECK or MANUAL_CHECK` |
| `401` | Missing or expired token | `Authentication required` |
| `403` | Role not allowed | `Access denied` |
| `404` | No rule with that id | `Compliance rule not found with id: '99'` |

## Database tables

Entities map to the Day 1 drafts in `backend/src/main/resources/db/schema/`:
`verification_sources`, `verification_records`, `compliance_rules`, `compliance_results`.
`application_id` and `document_id` are plain number columns for now. Foreign keys are added
after the Application (M1) and Document (M2) entities are merged.

## Notes

- These rules are a prototype configuration. Real checklists must come from the current
  AICTE Approval Process Handbook and authorised instructions.
- Results produced from these rules are decision support only. Final decisions stay with the
  competent AICTE authorities.
