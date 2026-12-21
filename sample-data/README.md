# Synthetic Test Documents (`sample-data/`)

> **Owner:** M2 (Document Ingestion & OCR Extraction)
> **Rule:** Never commit real institutional PII, personal Aadhaar/PAN numbers, or confidential AICTE filings. All files placed here must be synthetic or redacted fixtures.

## Purpose

This directory stores synthetic PDF and image fixtures used to test:

1. **M2 Upload & Validation:** Multipart upload, MIME/extension checks, max size limits, and UUID safe storage.
2. **M2 Text & OCR Extraction:** Digital PDF parsing (Apache PDFBox) and scanned PDF/image OCR (Tesseract).
3. **M3 Duplicate & Anomaly Detection:** Exact SHA-256 byte-duplicate checks and field mismatch comparisons against application payloads.
4. **M4 QR & Compliance Checks:** QR code decoding (ZXing) and checklist completeness verification.

## Suggested Folder Layout

```text
sample-data/
├── README.md
├── clean/          # Valid digital PDFs with selectable text and valid fields
├── scanned/        # Image-only PDFs and JPG/PNG scans for Tesseract OCR testing
├── mismatched/     # Synthetic documents with intentional field mismatches (M3 matrix)
├── duplicates/     # Identical byte-for-byte copies and re-encoded scans (M3 SHA-256)
└── invalid/        # Oversized, corrupted, or unsupported file types for negative tests
```

## Naming Convention

Use lowercase snake_case so fixtures are predictable across automated tests:

```text
<institution_code>_<document_type_code>_<scenario>.<ext>
```

Examples:
- `inst001_affiliation_letter_clean.pdf`
- `inst001_fire_noc_scanned.png`
- `inst002_land_certificate_mismatch_regid.pdf`
- `inst001_faculty_roster_duplicate_copy.pdf`

## Supported Document Type Codes (Baseline)

| `document_types.code` | Description | Typical Formats |
| --- | --- | --- |
| `AFFILIATION_LETTER` | University / Board affiliation approval letter | PDF |
| `FIRE_NOC` | Municipal / Fire Department No Objection Certificate | PDF, JPG, PNG |
| `LAND_CERTIFICATE` | Land ownership / lease registration document | PDF |
| `BUILDING_SAFETY` | Structural stability & building plan approval | PDF, PNG |
| `FACULTY_ROSTER` | Declared faculty qualification & count sheet | PDF |

## Notes

- Keep individual test fixtures small (under 1 MB where possible) so the repository stays fast to clone.
- Binary runtime uploads from the running application go to `uploads/` (git-ignored), never into `sample-data/`.
