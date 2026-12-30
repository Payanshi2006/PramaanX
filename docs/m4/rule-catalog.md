# Compliance Rule Catalog & Override Policies (M4, Day 9)

Documents the seeded default compliance rules, evaluation semantics, and
reviewer override rules.

## Default `EOA` Rule Catalog (`M4DefaultRuleCatalog`)

| Rule Code | Type | Document Type | Mandatory | Description |
|---|---|---|---|---|
| `EOA-DOC-01` | `REQUIRED_DOCUMENT` | `AFFILIATION_LETTER` | Yes | Affiliation letter must be uploaded |
| `EOA-DOC-02` | `REQUIRED_DOCUMENT` | `FIRE_NOC` | Yes | Valid Fire Safety NOC must be uploaded |
| `EOA-DOC-03` | `REQUIRED_DOCUMENT` | `LAND_CERTIFICATE` | Yes | Land ownership or lease certificate must be uploaded |
| `EOA-DOC-04` | `REQUIRED_DOCUMENT` | `BUILDING_SAFETY` | Yes | Building safety certificate must be uploaded |
| `EOA-EXP-01` | `EXPIRY_CHECK` | `FIRE_NOC` | Yes | Fire Safety NOC must not be expired |
| `EOA-MAN-01` | `MANUAL_CHECK` | *(none)* | No | Manual faculty qualification spot-check |

> Note: These rules are prototype defaults for demonstration and must be
> validated against the current AICTE Approval Process Handbook before any
> production use.

## Evaluation Rules

- **Mandatory missing document** → `NON_COMPLIANT`.
- **Optional missing document** → `NOT_APPLICABLE`.
- **Expired document (before today IST)** → `NON_COMPLIANT` if mandatory,
  `MANUAL_REVIEW_REQUIRED` if optional.
- **Expiring within 30 days (including today)** → `COMPLIANT` with a
  `WARNING:` reason shown as a yellow banner in the UI.
- **Unreadable expected expiry date** → `MANUAL_REVIEW_REQUIRED`.
- **Empty rule set for category** → HTTP `400` (`IllegalArgumentException`);
  never silently reported as `COMPLIANT`.
- **Verification gate** → Any non-`VERIFIED` latest verification record (or
  a record from a deactivated source) blocks an automatic `COMPLIANT` outcome.
- **Stale verification record** → Verification records created before a
  document's latest upload timestamp are ignored.

## Manual Override Policy

- Only `ADMIN` and `OFFICER` roles may call
  `POST /api/compliance/{applicationId}/results/{resultId}/override`.
- Only `MANUAL_REVIEW_REQUIRED` items (or previously overridden items) can be
  overridden.
- Overriding to `PENDING` is rejected.
- A justification comment between **10 and 500 characters** is required.
- Every override is recorded in the audit trail as `COMPLIANCE_OVERRIDDEN`
  with the rule code, previous status, new status, reviewer ID, and comment.
