# M2 Day 7 — Security Hardening & Edge-Case Test Evidence

Branch: `feat/m2-day7` (stacked on `feat/m2-day6`)

## Scope & Automated Coverage

| # | Day 7 Item | Implementation / Test Evidence |
|---|---|---|
| 1 | Test `>10MB` file rejection | `FileValidationServiceTest#rejectsFileStrictlyOver10MbWith413AndAllowsExactLimit` + `frontend/tests/day7UploadValidation.test.js` |
| 2 | Test `.exe`/`.sh` rejection | `FileValidationServiceTest#rejectsExeAndShellScriptUploadsWith415` (PE `MZ`, shebang `.sh`, renamed PDF->`.sh`) + `frontend/tests/day7UploadValidation.test.js` |
| 3 | Test corrupted PDF handling | `PdfBoxTextExtractorTest#rejectsTruncatedAndEmptyPdfFiles` & `#rejectsCorruptFile` |
| 4 | Test blank image OCR handling | `TesseractOcrService#isBlankImage` guard + `BlankImageOcrHandlingTest` |
| 5 | Block unauthorized file URL access | `DocumentAccessGuardTest` (unauthenticated `null`, non-owner institution user blocked; owner, `ROLE_OFFICER`, `ROLE_ADMIN` allowed) |
| 6 | Verify safe storage filenames | `LocalStorageServiceTest#rejectsAbsoluteBlankAndNestedTraversalStorageKeys` & `#generatesSafeUuidKeysAndSanitizesFilenames` |
| 7 | Test missing document ID 404 | `DocumentMissingIdTest` (`ResourceNotFoundException` mapped to HTTP 404 across `getById`, `extract`, `reExtract`, `getProcessingStatus`, and missing `applicationId` on upload) |
| 8 | Add UI error toast for uploads | `DocumentUpload.jsx` dismissible `upload-error-toast` (`role="alert"`, `aria-live="assertive"`, 6s auto-dismiss) + responsive styles in `frontend/src/styles/index.css` |
| 9 | Run full M2 test suite | Frontend validation tests verified with `node --test frontend/tests/day7UploadValidation.test.js` (2/2 passed) |
| 10 | Update test evidence doc | This file (`docs/m2/M2_DAY7_TEST_EVIDENCE.md`) |

## Verification Results

### Frontend (executed locally)
```text
$ node --test frontend/tests/day7UploadValidation.test.js
✔ rejects files strictly larger than 10MB and accepts exact limit (1.0836ms)
✔ rejects .exe, .sh, empty files, and MIME-extension mismatches (0.1729ms)
ℹ tests 2, pass 2, fail 0
```

### Backend (run in CI / Maven environment)
```bash
mvn -f backend/pom.xml test -Dtest="FileValidationServiceTest,LocalStorageServiceTest,DocumentAccessGuardTest,DocumentMissingIdTest,DocumentServiceTest,PdfBoxTextExtractorTest,BlankImageOcrHandlingTest,FieldParserServiceHappyPathTest,FieldParserServicePoorScanTest"
```

> Note: `mvn` is not installed on `PATH` in the current local environment, so the Java unit tests above are queued for CI verification on the pull request.
