# M2 Day 10 — Demo Run Verification Guide

Branch: `feat/m2-day10` (stacked on `feat/m2-day9`)

## 1. Valid PDF Demo Run

Run against a live backend (Docker or local Spring Boot):

```bash
BASE_URL="http://127.0.0.1:8080" \
JWT_TOKEN="<jwt>" \
APPLICATION_ID="1" \
sh backend/scripts/demo-valid-pdf.sh
```

Expected highlights:
- `POST /api/documents/upload` returns HTTP `201 Created` with `status: "UPLOADED"` and `documentTypeCode: "FIRE_NOC"`.
- `POST /api/documents/{id}/extract` returns HTTP `200 OK` with:
  - `extractionMethod`: `"PDFBOX"`
  - `extractionStatus`: `"COMPLETED"`
  - `readable`: `true`
  - `institutionName`: `"Apex Institute of Technology"`
  - `certificateNumber`: `"NOC/2026/FIRE-0012"`
  - `issueDate`: `"2026-01-15"`
  - `expiryDate`: `"2028-01-14"`

## 2. Blurry OCR Correction Demo Run

```bash
BASE_URL="http://127.0.0.1:8080" \
JWT_TOKEN="<jwt>" \
APPLICATION_ID="1" \
sh backend/scripts/demo-blurry-ocr-correction.sh
```

Expected highlights:
- Uploading `sample-data/m2/inst001_fire_noc_blurry_scan.png` runs `TESSERACT` OCR after `ImagePreprocessor` grayscale normalization.
- Low-contrast/blurred text triggers `lowConfidence: true` or `readable: false`.
- Applying a manual correction via `PUT /api/documents/{id}/extracted-data` updates the structured fields, sets `manuallyEdited: true`, preserves `originalRawText`, and logs `EXTRACTED_FIELD_EDITED` to the audit trail.
