# M2 Day 10 — Acceptance Checklist Sign-Off

Branch: `feat/m2-day10` (stacked on `feat/m2-day9` and `feat/m2-day8`)

| # | Day 10 M2 Item | Status | Artifact / Evidence |
| --- | --- | --- | --- |
| 1 | Test valid PDF demo run | Script & doc ready (live run pending Docker/backend) | [demo-valid-pdf.sh](../../backend/scripts/demo-valid-pdf.sh), [M2_DAY10_DEMO_RUN.md](M2_DAY10_DEMO_RUN.md) |
| 2 | Test blurry OCR correction run | Script & unit test ready (live run pending Docker/backend) | [demo-blurry-ocr-correction.sh](../../backend/scripts/demo-blurry-ocr-correction.sh), [ExtractionCorrectionAuditTest.java](../../backend/src/test/java/com/aicte/smartverify/extraction/service/ExtractionCorrectionAuditTest.java) |
| 3 | Verify reset script clears uploads | Ready (`CONFIRM_RESET=yes` safety guard + smoke script) | [reset-uploads.sh](../../backend/scripts/reset-uploads.sh), [verify-reset-uploads.sh](../../backend/scripts/verify-reset-uploads.sh) |
| 4 | Add final test screenshots | Synthetic contact sheet added (live UI screenshots pending Docker) | [m2-demo-pack-preview.png](assets/m2-demo-pack-preview.png) |
| 5 | Proofread module README | Done | `document/README.md`, `extraction/README.md` |
| 6 | Check API examples accuracy | Done | [document-upload-api.md](document-upload-api.md) |
| 7 | Clean temporary test output | Done | `.gitignore` (`uploads-test/`, `*.ocr.tmp`) |
| 8 | Add slide notes for M2 part | Done | [M2_SLIDE_NOTES.md](M2_SLIDE_NOTES.md) |
| 9 | Verify sample pack folder | Verified locally (5/5 passed) | [verify-sample-pack.py](../../backend/scripts/verify-sample-pack.py), [M2_SAMPLE_PACK_VERIFICATION.md](M2_SAMPLE_PACK_VERIFICATION.md) |
| 10 | Sign off acceptance checklist | Signed off for M2 code, docs, scripts, and fixtures | This document |

## Sign-Off Note

- **M2 Owner:** Member 2 (`m2@pramaanx.local`)
- **Date:** 2026-12-30
- **Environment caveat:** `docker` and `mvn` are not installed on this local Windows workstation; execute the live container demo scripts and Maven test suite in CI or a Docker-enabled host prior to tagging `v1.0.0`.
