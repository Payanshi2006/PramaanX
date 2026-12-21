# QR Verification Flow (ZXing)

Planned design. Implementation starts on Day 3.

## Steps
1. Load the uploaded image, or render PDF pages to images with PDFBox.
2. Decode the QR code with ZXing.
3. If no QR is found or it is blurry, set MANUAL_REVIEW_REQUIRED.
4. If the content is a URL, require HTTPS and an exact host match with an active `verification_sources.allowed_domain`.
5. If the URL is not allowed, do not open it. Set MANUAL_REVIEW_REQUIRED and record the reason.
6. Compare the source's details with the extracted data, where the source supports it.
7. Save a row in `verification_records`.

## Outcomes
| Case | Status |
|---|---|
| Source confirms details | VERIFIED |
| Details differ | MISMATCH_DETECTED |
| Source shows it has expired | EXPIRED |
| Source cannot be reached | SOURCE_UNAVAILABLE |
| No QR, unreadable or untrusted URL | MANUAL_REVIEW_REQUIRED |

A readable QR code alone does not prove a document is genuine.

## Dependencies
`com.google.zxing:core` and `com.google.zxing:javase` (to be added to `backend/pom.xml`).
