# Day 10 · M3 acceptance

**Automated checks passed for the local demo.** The run used synthetic PDFs, a seeded in-memory H2 database and a local Chromium browser. No live Gemini request or production deployment was tested. Human approval remains with the reviewer.

- [x] [Mismatch](comparison.png) — [live API test](../../../frontend/smoke/m3-demo.cjs) found one HIGH, OPEN registration ID mismatch. Repeating analysis added none.
- [x] [Duplicate](duplicate.png) — [renamed copy test](../../../frontend/smoke/m3-duplicate.cjs) found one shared finding across two applications.
- [x] [Advisory label](advisory-fixture.png) — [browser test](../../../frontend/smoke/m3-view.cjs) checked the list and detail dialog with a simulated advisory response. The local comparison showed masked evidence.
- [x] [Fallback](../../../backend/src/test/java/com/aicte/smartverify/anomaly/service/DayFiveIntegrationTest.java) — both missing credentials and a simulated network exception preserved the local finding without creating an advisory finding.
- [x] [Evidence downloads](../../../frontend/smoke/m3-evidence.cjs) — four links returned the exact bytes of three source PDFs. Swapped document and version IDs returned 404. Anonymous requests returned 401.
- [x] Reviewed the [module guide](../../../backend/src/main/java/com/aicte/smartverify/anomaly/README.md), [speaker notes](slide-notes.md) and [prompt reference](../gemini.md).

Regression run passed all 65 frontend tests and 69 selected backend tests covering anomalies and extraction correction auditing. ESLint passed for the changed evidence utility and its test.
