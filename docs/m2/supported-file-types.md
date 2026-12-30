# Supported File Types & Upload Limits (Owner: M2)

Reference contract for files accepted by the PramaanX document ingestion pipeline (`POST /api/documents/upload` and `POST /api/applications/{id}/documents`).

## Accepted Formats

| Format | Extension(s) | MIME Type | Magic Bytes / Signature | Extraction Path |
| --- | --- | --- | --- | --- |
| PDF | `.pdf` | `application/pdf` | `%PDF-` (`25 50 44 46 2D`) | PDFBox text extraction; Tesseract OCR fallback for scanned pages (`HYBRID` / `TESSERACT`) |
| JPEG | `.jpg`, `.jpeg` | `image/jpeg` | `FF D8 FF` | Image preprocessing + Tesseract OCR |
| PNG | `.png` | `image/png` | `89 50 4E 47 0D 0A 1A 0A` | Image preprocessing + Tesseract OCR |

## Enforced Size & Page Limits

| Limit | Value | Error / Handling |
| --- | --- | --- |
| Maximum file size | `10 MB` (`10,485,760` bytes) | HTTP `413 Payload Too Large` |
| Maximum multipart request size | `12 MB` | Spring multipart limit (aligned with Nginx `client_max_body_size 12m`) |
| Maximum PDF page count | `50` pages | `ExtractionException` (`FAILED` extraction status) |
| Maximum rendered / image pixels | `40,000,000` pixels | `ExtractionException` to guard JVM heap against oversized scans |

## Explicitly Rejected Files

- Empty (`0`-byte) uploads (`400 Bad Request`).
- Executables and scripts (`.exe` / PE `MZ`, `.sh` / `#!`, renamed binaries with mismatched magic bytes) (`415 Unsupported Media Type`).
- Unsupported document formats (`.docx`, `.xlsx`, `.zip`, `.svg`, `.html`) (`415 Unsupported Media Type`).
- Password-protected or truncated/corrupted PDFs fail extraction cleanly without crashing the API.

## Preview & Download Security

- Files are stored under UUID-based keys inside `LOCAL_STORAGE_DIR` (never client filenames).
- Inline `/preview` and `/download` responses set `Cache-Control: no-store`, `X-Content-Type-Options: nosniff`, and sanitized `Content-Disposition` filenames.
