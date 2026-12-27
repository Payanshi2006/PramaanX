# Supported QR Types & Content Safety (M4, Day 6)

Documents which QR code images and payload types are accepted by `QrReaderService`
and `VerificationService`, and how invalid or unsafe content is handled.

## Supported Image Formats

| Format | Detection | Outcome |
|---|---|---|
| PNG (`.png`) | Magic bytes (`89 50 4E 47`) | Decoded with ZXing (`BarcodeFormat.QR_CODE`) |
| JPEG (`.jpg`, `.jpeg`) | Magic bytes (`FF D8 FF`) | Decoded with ZXing (`BarcodeFormat.QR_CODE`) |
| PDF (`.pdf`) | Magic bytes (`%PDF-`) | Routed to digital signature stub (`MANUAL_REVIEW_REQUIRED`) |
| Executables, scripts, archives, Office docs | Blocked extensions | Rejected to `MANUAL_REVIEW_REQUIRED` (no HTTP 500) |

## Supported Barcode Format

- Only `QR_CODE` (UTF-8 encoded) is scanned.
- Other 1D/2D barcode formats (Code 128, EAN-13, DataMatrix, PDF417) are ignored
  and treated as `MISSING_QR` -> `MANUAL_REVIEW_REQUIRED`.
- Images that are blank, too small, or overly blurry are flagged as
  `BLURRY_OR_UNREADABLE` -> `MANUAL_REVIEW_REQUIRED`.

## Supported Payload Types

| Payload Type | Handling | Verification Status |
|---|---|---|
| `https://` URL matching an active `VerificationSource.allowedDomain` (exact host, port 443 or default, no credentials) | Matched to registered source (not auto-opened) | `VERIFICATION_PENDING` |
| `http://`, non-443 port, IP literal, `localhost`, `.local`, embedded credentials, or non-allowlisted domain | Blocked (never opened); recorded as `QR URL blocked (not opened): ...` | `MANUAL_REVIEW_REQUIRED` |
| `javascript:`, `data:`, `file:`, `vbscript:` URIs | Blocked (never opened); prefixed with `Invalid QR content warning:` | `MANUAL_REVIEW_REQUIRED` |
| Empty payload, unexpected ASCII control characters, or length > 2048 chars | Rejected; prefixed with `Invalid QR content warning:` | `MANUAL_REVIEW_REQUIRED` |
| Plain text (non-URL, printable, <= 2048 chars) | Stored for human inspection | `MANUAL_REVIEW_REQUIRED` |

## Limitations & Principles

- A readable QR code alone does **not** prove authenticity; only confirmed source
  records produce `VERIFIED`.
- The backend never fetches QR URLs automatically, protecting against SSRF.
- Verification runs on stored documents are recorded in the application audit log
  as `VERIFICATION_RUN`.
