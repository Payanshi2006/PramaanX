# Extraction Module (Owner: M2)

Extracts raw text, readability signals, and structured fields from uploaded PDF and image documents using Apache PDFBox and Tesseract OCR.

## Packages

`controller` / `service` / `repository` / `entity` / `dto`

## Extraction Pipeline

1. **Inspect Document:** Load the stored file referenced by `documents.storage_key` and inspect its MIME type (`application/pdf`, `image/jpeg`, `image/png`).
2. **Primary PDF Text Extraction (PDFBox):** For PDFs, extract embedded text using `PDFTextStripper` and record `page_count`.
3. **OCR Fallback (Tesseract):** For image uploads (`JPG`/`PNG`) or scanned PDFs where extracted text falls below the readability threshold, render PDF pages at 300 DPI via PDFBox `PDFRenderer` and run Tesseract OCR.
4. **Normalize & Persist (`extracted_data`):** Store `raw_text`, normalized `structured_fields` JSON, `extraction_method` (`PDFBOX`, `TESSERACT`, `HYBRID`), `confidence_score`, and `readable` flag, then update `documents.status` (`EXTRACTED` or `FAILED`).

## Downstream Consumers

- **M3 (Anomaly & AI):** Reads normalized extracted fields and `readable` metadata to run Gemini comparison and cross-document checks.
- **M4 (Verification & Compliance):** Reads extracted reference numbers, dates, and text alongside ZXing QR results.

## References

- Schema draft: `src/main/resources/db/schema/extracted_data.sql`
- PDFBox integration notes: [pdfbox-notes.md](../../../../../../../../docs/m2/pdfbox-notes.md)
- Tesseract OCR setup guide: [tesseract-setup.md](../../../../../../../../docs/m2/tesseract-setup.md)
- Supported file types & limits: [supported-file-types.md](../../../../../../../../docs/m2/supported-file-types.md)
- OCR limitations & fallbacks: [ocr-limitations.md](../../../../../../../../docs/m2/ocr-limitations.md)
- Day 8 container test evidence: [M2_DAY8_CONTAINER_TEST_EVIDENCE.md](../../../../../../../../docs/m2/M2_DAY8_CONTAINER_TEST_EVIDENCE.md)
- Day 9 test result summary: [M2_DAY9_TEST_RESULTS.md](../../../../../../../../docs/m2/M2_DAY9_TEST_RESULTS.md)

## Running OCR locally

Install Tesseract (see `docs/m2/tesseract-setup.md`) and set `TESSDATA_PREFIX` to the folder that contains `eng.traineddata`.

## Endpoints (JWT required)

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/documents/{id}/extract` | Extract (or re-extract) and save text and structured fields |
| PUT | `/api/documents/{id}/extracted-data` | Apply an audited manual correction while preserving original OCR text |
| GET | `/api/documents/{id}/processing-status` | Fetch latest extraction status and readability summary |
| GET | `/api/applications/{id}/documents` | List documents of an application |
| GET | `/api/documents/{id}/download` | Download the stored file as an attachment |
| GET | `/api/documents/{id}/preview` | Preview the stored file inline (`nosniff`, `no-store`) |

ADMIN and OFFICER can access every document; other users can access only documents belonging to their own institution.
