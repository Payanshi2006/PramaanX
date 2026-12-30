# M4 Synthetic QR Sample Pack

These synthetic images are generated with ZXing for repeatable verification
and Docker demo checks. They contain no real certificates or personal data.

| File | Decoded Content | Expected Outcome |
|---|---|---|
| `valid-qr-aicte.png` | `https://verify.example.gov.in/cert/EOA-2026-001` | `VERIFICATION_PENDING` (matches `AICTE Demo QR Registry`) |
| `invalid-qr-untrusted.png` | `https://untrusted.evil.test/fake/EOA-2026-999` | `MANUAL_REVIEW_REQUIRED` (`QR URL blocked (not opened)`) |
| `invalid-qr-unsafe-scheme.png` | `javascript:alert(1)` | `MANUAL_REVIEW_REQUIRED` (`Invalid QR content warning: unsafe URI scheme blocked`) |
| `blurry-qr-sample.png` | Low-contrast / unreadable image | `MANUAL_REVIEW_REQUIRED` (`BLURRY_OR_UNREADABLE`) |

## Enabling Default M4 Seeders

Set `APP_SEED_M4_DEFAULTS=true` (or `APP_SEED_DEMO_DATA=true` with
`DEMO_USER_PASSWORD` for the full demo pack) on startup. Both seeders are
idempotent and skip rows that already exist.
