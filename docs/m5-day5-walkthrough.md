# M5 Day 5 integration walkthrough

Scope: one consolidated Application Detail workspace, real dashboard counts,
status chart and personal notifications. Existing M1-M4 modules are reused.

## Run and inspect

Start backend/MySQL with the existing local DB and JWT environment, then run
`npm ci` and `npm run dev` in frontend. Run `mvn test` in backend and
`npm run lint`, `npm test`, `npm run build` in frontend.

1. Sign in with an existing Institution account (or register via the normal flow).
2. Add an institution and create an application; the server creates a DRAFT.
3. Open Documents and upload a synthetic PDF using an active server type.
   Watch byte-transfer progress; 100% sent is not treated as saved until the API succeeds.
4. Download the original through the authenticated file endpoint.
5. Open Extraction review. Initially an unprocessed file is explicitly not extracted.
   Run extraction; review returned status/raw text and any unreadable/failed warning.
6. Refresh the page and return to the same tab/document through the URL.
   Saved extraction is read without rerunning OCR. An older version is clearly flagged.
7. Use an Officer/Admin account to open Anomalies. Compare available readable
   extractions and make only valid review transitions with an explicit reason.
   One document may have no comparison pairs; this is not a failed verification.
8. Open Compliance. At this baseline the evaluation endpoint is not implemented:
   expect **Compliance integration pending** or an unavailable-service error, never
   Compliant or a fake checklist. The existing generic backend handler may return
   500 rather than 404 for an unimplemented route.
9. Open Verification history. Verify the stored file using its authenticated bytes.
   PDF signature stubs/unavailable sources must remain manual review, not Verified.
10. Open Audit timeline and page through actual recorded events. Upload events exist;
    extraction/anomaly/verification events are not backfilled into this separate table.
11. Open notifications; mark one or the visible page read. Follow the notification
    into its Documents/Audit tab. Dashboard unread counts refresh after real writes.
12. Check the status chart's count table and links into filtered Applications.
    Focus/visibility/activity refreshes real server counts; unavailable data is not zero.

## Current integration boundaries

- M2 POST `/api/documents/{id}/extract` exists. No field-correction PUT is invented.
- M5 GET `/api/applications/{id}/extractions` is a read-only bridge over M2's saved
  extraction repository, guarded by application and document access policies.
  It returns `{document:DocumentResponseDto,extraction:ExtractedDataResponse|null,
  currentVersion:boolean}` per readable document. Unknown/old version IDs stay stale.
- M4 GET `/api/compliance/{applicationId}` remains a pending endpoint. The UI adapter
  expects an array of `{id?,ruleCode,description?,status,reason?}` or nested rule metadata.
  This is a handoff expectation, not an existing evaluation engine. Missing, empty,
  unknown, non-compliant and manual-review outcomes remain distinct.
- M4 history and multipart verification APIs exist; no qrPayloadOverride or caller
  checkedByUserId is sent by the UI. Signing/reviewer decisions remain human workflows.
- Application/query parameters select only documents returned by authorized APIs.
- Live MySQL/OCR/Gemini/registry availability must be verified on the configured
  environment before calling this a complete live end-to-end integration milestone.

## Acceptance evidence

Automated unit/controller tests cover read-only extraction access, version staleness,
API shapes, count consistency and conservative outcome labels. A controlled API
browser walkthrough covers the integrated UI; it does not replace a live MySQL run.
Record live environment-specific results separately and never use real institutional
records in committed fixtures.

Verified in the isolated working copy: backend regression suite and new read-bridge
tests passed; frontend lint, unit tests and build passed. The controlled browser
walkthrough passed login/institution/application creation, two uploads, original
download, saved extraction and refresh, reviewer transition, conservative source
check results, compliance missing/empty/malformed handling, count validation,
page-level notification reads, contextual navigation and 390px keyboard/tab layout.
The screenshots use synthetic fixtures. Live MySQL, Tesseract, Gemini and external
verification sources were not exercised by that browser run.

## Latest main integration

Merged team main through `9bc660f` without rewriting the published M5 commits.
The newer M3 review dialog, required comment preservation, Advisory AI/failure
labels, version-scoped evidence downloads and post-commit duplicate integration
remain in place. The M5 anomaly callback still refreshes workspace counts.
Saved extraction review now prefers the current-version repository lookup used by
M3, then falls back to a clearly stale result only when the current version has no
extraction. A regression test covers late completion of an older file's extraction.

The combined copy passed backend tests, frontend checks and the controlled browser
walkthrough, including failed-modal-save comment preservation and evidence download.
