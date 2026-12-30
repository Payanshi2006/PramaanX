# M2 Slide Notes — Document Ingestion & OCR Extraction

Use these concise talking points for the **Member 2 (M2)** section of the final PramaanX presentation.

## Slide 1: Safe Document Ingestion
- Accepts **PDF, JPG, and PNG** up to **10 MB** (verified by extension + magic bytes, not just client MIME headers).
- Rejects executables/scripts (`.exe`, `.sh`) with `415 Unsupported Media Type` and oversized files with `413 Payload Too Large`.
- Stores uploads under **UUID storage keys** inside a persistent Docker volume (`/data/uploads`) so raw client filenames never touch the filesystem.
- Streams bytes through **SHA-256** during upload to power M3's exact-duplicate detector without extra disk reads.

## Slide 2: Hybrid Text & OCR Extraction
- **Digital PDFs** go through **Apache PDFBox** (`PDFTextStripper`, up to 50 pages).
- **Scanned PDFs & Images** are normalized to grayscale by `ImagePreprocessor` (capped at 40M pixels) and sent to **Tesseract OCR** (`eng.traineddata` pre-verified inside `backend/Dockerfile`).
- Mixed documents automatically report `HYBRID` extraction method and per-field confidence scores.
- Blank or uniform images are skipped safely before invoking native OCR.

## Slide 3: Reliability, Auditability & Human-in-the-Loop
- Low-contrast or blurry scans are flagged (`readable = false`) with human-readable reasons by `UnreadableScanFlagger`.
- Officers/Admins can preview documents inline (`nosniff`, `no-store`) and correct extracted fields via `PUT /api/documents/{id}/extracted-data`.
- Original OCR text (`originalRawText`) is preserved, and every edit is logged to the **audit trail** (`EXTRACTED_FIELD_EDITED`).

## Live Demo Sequence (90 seconds)
1. Upload `inst001_fire_noc_valid.pdf` -> show `PDFBOX` extraction + structured dates/cert ID.
2. Upload `inst001_fire_noc_blurry_scan.png` -> show low-confidence/unreadable flag.
3. Submit a manual field correction -> show updated values + preserved original OCR text + audit entry.
4. Highlight `sample-data/m2/` (valid, expired, mismatch, duplicate, blurry scan) and `backend/scripts/reset-uploads.sh` for repeatable demos.
