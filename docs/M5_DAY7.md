# M5 Day 7 — UI hardening and test evidence

Branch: `feature/m5-ui-hardening-day7`. Built on the latest team commit `453bc9a` without rewriting previous work.

## Sprint checklist

| Day 7 task | Implementation and evidence |
| --- | --- |
| 401 auto-logout | Current-session 401 clears the stored session, redirects to login, explains expiry, and preserves the internal return path. Browser smoke asserts all four. Existing interceptor tests cover stale tokens. |
| Empty screens | Empty applications, dashboard, notifications, documents, audit, compliance and anomaly views are exercised in the browser. Malformed audit/inbox pages fail into retryable error states instead of crashing. |
| Chart counts | Frontend rejects inconsistent/invalid totals. Backend test reconciles every application/document status with repository fixtures and respects visibility tests. Browser checks the chart, count table and summary card against the same fixture response. |
| Mobile scrolling | At 320px and 390px, long titles/institution names stay inside a keyboard-scrollable table. Explicit column widths prevent a title collapsing into a very narrow column. Whole-page horizontal overflow is checked. |
| Inline errors | Client errors associate with fields; server errors retain known field names and focus the first rejected field after rendering. Browser exercises a rejected application title. 422 and 429 messages are handled. |
| Routes | Reports now links to real application workspaces. Smoke checks report links, clear-filters navigation, unknown route recovery, 403 without logout, 404 and 500 retry. |
| Accessible labels | Contextual names identify report application IDs, repeated finding review buttons, notification read buttons and retry targets. Table scroll instructions are associated with its focusable region. |
| PDF with zero anomalies | Real renderer fixture retains `Saved findings: 0`, DRAFT status, missing-compliance explanation, and no approval inference. The browser downloads the generated fixture. |
| PDF with flags | PDF totals reconcile against three saved findings across severity/review statuses. Advisory labels, non-compliant rule reason, masked evidence and source version references remain visible. Browser downloads the generated fixture. |
| Smoke checklist | Isolated pinned Playwright harness at `frontend/smoke/day7.cjs` runs seven scenario groups with no live user accounts. Screenshots/downloads go into ignored `frontend/smoke/artifacts/`. |

## Reproduce

Prerequisites: Java 25, Maven on PATH, Node compatible with `frontend/package.json`, and Microsoft Edge installed. Commands below use three terminals from the project root.

Generate the backend fixtures and run regression tests:

```powershell
cd backend
mvn test
```

Run the frontend tests/build, then leave the temporary server running:

```powershell
cd frontend
npm ci
npm test
npm run build
npm run dev -- --host 127.0.0.1 --port 5179 --strictPort
```

Run browser checks in another terminal:

```powershell
cd frontend/smoke
npm ci
npm test
```

Optional smoke settings: `SMOKE_BASE_URL` (default `http://127.0.0.1:5179`), `SMOKE_API_ORIGIN` (must match the frontend API origin; default `http://localhost:8080`), and `SMOKE_BROWSER_CHANNEL` (default `msedge`). The browser harness intercepts API calls with fixtures; no backend server is needed for it.

## Observed results

- Backend: 273 tests passed, zero failures/errors/skips. Targeted PDF tests also passed after word-wrap refinement.
- Frontend: 51 tests passed; production build and ESLint on Day 7 changed JS/JSX files passed.
- Browser: all seven scenario groups passed, including both mobile widths and both real generated PDF fixtures.
- Visual inspection: mobile table containment plus all pages of the zero/flagged PDF fixtures checked; long PDF prose now wraps at word boundaries.
- Full-project lint retains two existing `react-hooks/set-state-in-effect` findings in `ExtractedFieldEditForm.jsx` and `FilePreviewModal.jsx`. Those files are unchanged.

Counts are verified with repository/API fixtures, not a running MySQL database. Live database persistence, production API behavior and a comprehensive accessibility audit were not exercised. Existing reviewer decision submission remains dependent on M1's workflow API. Standard PDF font coverage and storage-retention limitations remain as documented in `M5_DAY6.md`.
