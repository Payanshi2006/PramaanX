# Verification Source Registry & Manual-Review Policies (M4, Day 9)

Defines how authorised verification sources are registered, validated, and
used by the Verification module.

## Registered Default Sources (`M4DefaultSourceCatalog`)

| Source Name | Method | Allowed Domain | Purpose |
|---|---|---|---|
| `AICTE Demo QR Registry` | `QR` | `verify.example.gov.in` | Demo QR allowlist target for `sample-data/m4/valid-qr-aicte.png` |
| `State Fire Safety Portal` | `PORTAL` | `firenoc.example.gov.in` | Demo external portal reference |
| `Manual Official Verification` | `MANUAL` | *(none)* | Fallback source for official human verification |

Enable idempotent seeding with `APP_SEED_M4_DEFAULTS=true` (or
`APP_SEED_DEMO_DATA=true` with `DEMO_USER_PASSWORD`).

## Admin Registry Endpoints

| Method | Path | Access | Notes |
|---|---|---|---|
| `GET` | `/api/verification/sources` | `ADMIN`, `OFFICER` | Supports `?active=true` |
| `GET` | `/api/verification/sources/{id}` | `ADMIN`, `OFFICER` | Returns `404` when missing |
| `POST` | `/api/verification/sources` | `ADMIN` | Enforces unique name & valid hostname |
| `PUT` | `/api/verification/sources/{id}` | `ADMIN` | Rejects duplicate name collisions |
| `DELETE` | `/api/verification/sources/{id}` | `ADMIN` | Soft-deactivates (`active = false`) |

## Domain & Safety Policies

- `QR`, `API`, and `PORTAL` sources require a bare hostname without scheme,
  port, path, or whitespace (lowercase, trailing dots stripped).
- `localhost` and `.local` hosts are always rejected.
- Deactivated sources are retained for historical auditability, but their
  verification records can never produce an automatic `COMPLIANT` outcome.

## Manual-Review Policy

The following outcomes always route to `MANUAL_REVIEW_REQUIRED`:
- Missing, blurry, low-contrast, blank, or transparent-corrupt QR images.
- Non-allowlisted domains, non-HTTPS schemes, IP literals, embedded credentials,
  or unsafe URI schemes (`javascript:`, `data:`, `file:`, `vbscript:`).
- Plain-text QR payloads (non-URL).
- PDF files (digital signature marker stub only; no chain verification).
- Unsupported file formats (executables, scripts, archives, Office docs).
- Unavailable verification sources (`SOURCE_UNAVAILABLE` never becomes `VERIFIED`).
