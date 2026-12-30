# M2 Synthetic Demo Document Pack (`sample-data/m2/`)

> **Owner:** M2 (Document Ingestion & OCR Extraction)
> **Rule:** Synthetic fixtures only — no real institutional PII or confidential filings.

| File | Document Type | Expected Outcome |
| --- | --- | --- |
| `inst001_fire_noc_valid.pdf` | `FIRE_NOC` | Extracts `Apex Institute of Technology`, `NOC/2026/FIRE-0012`, issue `15-01-2026`, valid upto `14-01-2028` |
| `inst001_fire_noc_expired.pdf` | `FIRE_NOC` | Extracts `Valid Upto: 31-12-2024`; flagged as expired by compliance rules |
| `inst001_fire_noc_mismatch_name.pdf` | `FIRE_NOC` | Extracts `Bharat Polytechnic and Engineering College`; triggers institution name mismatch against `Apex Institute of Technology` |
| `inst001_fire_noc_duplicate.pdf` | `FIRE_NOC` | Exact byte-for-byte SHA-256 copy of `inst001_fire_noc_valid.pdf`; triggers duplicate detection across applications |
| `inst001_fire_noc_blurry_scan.png` | `FIRE_NOC` | Low-contrast blurred raster scan (`640x420`); exercises Tesseract OCR preprocessing and unreadable-scan flagging |

## Usage with Docker

See [docs/m2/tesseract-setup.md](../../docs/m2/tesseract-setup.md) and [docs/m2/M2_DAY8_CONTAINER_TEST_EVIDENCE.md](../../docs/m2/M2_DAY8_CONTAINER_TEST_EVIDENCE.md).
