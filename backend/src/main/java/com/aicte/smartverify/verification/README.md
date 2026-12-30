# Verification Module (Owner: M4)

Checks a submitted document against an authorised source (QR code, digital signature, official API or portal, or manual confirmation).

## Packages
`controller` / `service` / `repository` / `entity` / `dto`

## Statuses
| Status | Meaning |
|---|---|
| VERIFIED | An authorised source confirmed the details |
| MISMATCH_DETECTED | The source returned different details |
| EXPIRED | The source shows the document is no longer valid |
| VERIFICATION_PENDING | Check not completed yet |
| SOURCE_UNAVAILABLE | The source could not be reached |
| MANUAL_REVIEW_REQUIRED | Automated check is not possible or inconclusive |

## Principles
- An unavailable source is never treated as VERIFIED.
- Every check records the source, timestamp and result.
- Results are advisory. Authorised officials make the final decision.

## Endpoints used by the screens
- `POST /api/verification/{documentId}/stored`: check the uploaded file (ownership checked).
- `GET /api/verification/{documentId}/history`: history tab.
- `GET /api/verification/manual-review-queue`: review queue (ADMIN, OFFICER) — uses a single latest-per-document query to avoid N+1 lookups.

## Demo QR Pack & Seeders
- Synthetic QR fixtures live in `sample-data/m4/` (`valid-qr-aicte.png`, `invalid-qr-untrusted.png`, `invalid-qr-unsafe-scheme.png`, `blurry-qr-sample.png`).
- Set `APP_SEED_M4_DEFAULTS=true` (or `APP_SEED_DEMO_DATA=true`) to auto-seed default sources from `M4DefaultSourceCatalog` idempotently.
- ZXing decoding runs in `java.awt.headless=true` mode for Linux/Docker containers (verified by `QrHeadlessLinuxCompatibilityTest`).

## Limits
- QR codes are read from PNG and JPG only (transparent PNGs flattened onto white); PDFs go to manual review.

## Documentation Index
- `docs/m4/verification-registry.md`: source registry endpoints, domain rules, and manual-review policies.
- `docs/m4/supported-qr-types.md`: supported image formats and QR content safety rules.
- `docs/m4/verification-api.md`: document verification endpoints.
- `docs/m4/limitations.md`: Day 7 security checks and known boundaries.
- `docs/m4/day9-test-results.md`: Day 9 full test result summary.
