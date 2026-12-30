# Compliance Module (Owner: M4)

Evaluates an application against configurable checklist rules.

## Packages
`controller` / `service` / `repository` / `entity` / `dto`

## Flow
1. Load the active rules for the application category.
2. Check each rule against the application's documents.
3. Save one result per rule, with a reason and the evidence document.
4. Send unclear cases to manual review.

## Principles
- Rules are stored in the database, not hard-coded.
- Results are advisory. Authorised officials make the final decision.

## Connections
- Documents: `ApplicationDocumentSnapshotProvider` reads M2's documents and current-version extraction.
- Application screen: the Compliance tab runs `POST /api/compliance/{applicationId}/run?category=EOA`.
- Summary: `GET /api/compliance/{applicationId}/summary` drives the Manual Review Required badge.

## Setup before a demo
Enable automatic idempotent seeding with `APP_SEED_M4_DEFAULTS=true`
(or `APP_SEED_DEMO_DATA=true` with `DEMO_USER_PASSWORD`). `ComplianceRuleSeeder`
loads the 6 default `EOA` rules from `M4DefaultRuleCatalog` without duplicates.
You can also create rules manually as ADMIN with `POST /api/compliance/rules`
(see `docs/m4/compliance-rules-api.md`). `requiredDocumentType` must equal a `document_types.code`.

## Limits
- Applications have no category field, so the screen uses `EOA`.
- A confidently read document with no detected expiry date is treated as having none.

## Documentation Index
- `docs/m4/rule-catalog.md`: seeded EOA rules, evaluation logic, and override policy.
- `docs/m4/compliance-rules-api.md`: rule CRUD endpoints.
- `docs/m4/compliance-evaluation-api.md`: checklist evaluation & override endpoints.
- `docs/m4/limitations.md`: Day 7 security checks and known boundaries.
- `docs/m4/day9-test-results.md`: Day 9 full test result summary.
