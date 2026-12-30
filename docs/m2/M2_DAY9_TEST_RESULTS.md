# M2 Day 9 — Feature Freeze, Bug Bash & Test Result Summary

Branch: `feat/m2-day9` (stacked on `feat/m2-day8`)

## Scope Completed

| # | Day 9 Task | Artifact / Evidence |
| --- | --- | --- |
| 1 | Fix OCR bug #1 | `ImagePreprocessor` now guards against `null`/non-positive dimensions and prevents upscaling above `40,000,000` pixels (`ImagePreprocessorTest`). |
| 2 | Fix preview bug #2 | `DocumentFileController` now sends `X-Content-Type-Options: nosniff`, sanitizes `Content-Disposition` filenames, and falls back safely on invalid/blank MIME types (`DocumentFileControllerTest`). |
| 3 | Add temp-file cleanup helper | `TempFileCleanupHelper` provides quiet deletion and `AutoCloseable` scoped temp files (`TempFileCleanupHelperTest`). |
| 4 | Document supported file types | [supported-file-types.md](supported-file-types.md) |
| 5 | Document OCR limitations | [ocr-limitations.md](ocr-limitations.md) |
| 6 | Save test result summary | This document (`docs/m2/M2_DAY9_TEST_RESULTS.md`). |
| 7 | Clean unused DTO fields | Removed unused client-supplied `institutionId` and `uploadedBy` fields from `DocumentUploadDto`. |
| 8 | Format code consistently | Cleaned import order and blank-line formatting in `DocumentExtractionService`. |
| 9 | Add docstrings to services | Added Javadoc comments to `PdfBoxTextExtractor` and `TextExtractionService`. |
| 10 | Update module README | Updated `document/README.md` and `extraction/README.md` with Day 8–9 links and limits. |

## Verification Suite (CI / Maven)

```bash
mvn -f backend/pom.xml test -Dtest="ImagePreprocessorTest,TempFileCleanupHelperTest,TesseractOcrServiceLinuxPathTest,DocumentFileControllerTest,DocumentAccessGuardTest,DocumentMissingIdTest,DocumentServiceTest,FileValidationServiceTest,LocalStorageServiceTest,PdfBoxTextExtractorTest,BlankImageOcrHandlingTest,FieldParserServiceHappyPathTest,FieldParserServicePoorScanTest"
```

## Local Verification Note

- `mvn` and `docker` are not installed on `PATH` in this local Windows environment, so Java compilation and unit tests are queued for CI execution.
- All modified files were inspected for syntax, imports, and consistency, and `git diff` was verified clean before committing.
