# M3 anomaly detection

M3 checks uploads for exact duplicates and compares extracted fields across documents in an application. Officers and admins review the evidence. Findings never change an application decision automatically.

## Reading a comparison

1. Extract at least two current documents with readable, labeled fields. Open the application's Anomalies tab and select **Compare documents**.
2. Check how many pairs ran. A skipped comparison gives no assurance about the documents. Zero new findings can mean the same pair was already analyzed.
3. Match each masked value to its version before downloading evidence. Document A and Document B indicate comparison order. Neither is automatically authoritative.
4. For advisory AI, check both the reference document and the document under review. If an AI check fails, use the local findings and original documents. A failed check cannot establish a match.

Read the [deterministic rules](../../../../../../../../docs/m3/deterministic-rules.md), [AI safeguards and privacy limits](../../../../../../../../docs/m3/ai-safeguards.md) and [Day 9 verification results](../../../../../../../../docs/m3/day9-results.md).

## Reviewer API

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/validation/{applicationId}/analyze` | Run comparisons and report skipped documents and advisory failures |
| GET | `/api/anomalies/{applicationId}` | List findings, optionally filtered with `?severity=HIGH`, `MEDIUM` or `LOW` |
| GET | `/api/anomalies/{applicationId}/summary` | Count all findings by status and severity, independently of the list filter |
| POST | `/api/anomalies/{id}/review` | Submit a status and a required reason |
| GET | `/api/anomalies/{id}/documents/{documentId}/versions/{versionId}` | Download an evidence version linked to that finding |

## Storage

Apply the drafts under `src/main/resources/db/schema` in this order in an empty MySQL 8.0.16+ schema.

1. `ai_analysis.sql` records one Gemini attempt per row. Only validated responses can succeed. Store a sanitized error code on failure.
2. `document_comparisons.sql` stores the smaller version ID first. Reuse the row on a retry with the same method and rule version.
3. `anomalies.sql` links a finding to exactly one attempt or comparison. Save findings and their successful source in one transaction. Use evidence JSON with source field references and masked values.

Version IDs refer to M2 document versions. Existing schemas without automatic Hibernate updates also need the advisory link in `m3_day5.sql`. Use UTC timestamps and store enum values as strings.

## Review

New findings start OPEN. A reviewer moves them to IN_REVIEW and then DISMISSED or CONFIRMED. Confirmed issues become RESOLVED after correction. Each decision records reviewer identity, time and reason. The audit timeline excludes private comments.

See the [Gemini contract](../../../../../../../../docs/m3/gemini.md), [duplicate plan](../../../../../../../../docs/m3/sha256.md) and [test matrix](../../../../../../../../docs/m3/mismatch-tests.md).

## Local demo with MySQL

The standalone [Compose file](../../../../../../../../compose.m3.yaml) runs the backend on 127.0.0.1:18081 with MySQL 8.4. Use Docker Desktop with Linux containers, PowerShell 7, Java 25 and Maven. Package the backend from the repository root before starting containers.

```powershell
Push-Location backend
mvn.cmd -B package '-Dtest=com.aicte.smartverify.anomaly.**.*Test'
Pop-Location
```

Set DB_PASS and JWT_SECRET privately in your shell or an ignored root .env file. Use a stable database password and a Base64 JWT secret containing at least 32 random bytes. Keep both stable when reusing the volumes. For the synthetic demo, set APP_SEED_DEMO_DATA=true and DEMO_USER_PASSWORD before first startup. Leave GEMINI_API_KEY and GEMINI_MODEL empty for deterministic offline operation. To opt in to external advisory comparisons, set both variables on the backend only. Never share rendered Compose configuration or container environment dumps.

```powershell
docker compose -f compose.m3.yaml config -q
docker compose -f compose.m3.yaml up -d
$env:VITE_API_BASE_URL = 'http://127.0.0.1:18081/api'
Push-Location frontend
npm.cmd run dev
Pop-Location
```

Use a fresh frontend process on localhost:5173. Follow the [demo pack walkthrough](../../../../../../../../sample-data/m3/README.md). The synthetic PDFs use embedded text and require no OCR language packs. A local mismatch stays visible if advisory analysis is unavailable. Confidence describes the evidence quality and severity describes review priority. Neither grants approval.

The service loads existing rule keys for all current versions in one query. Comparing 20 documents still requires checking 190 pairs. Correcting an extraction changes its rule key so the service can compare the pair again.

## Day 10 acceptance run

Use a fresh, isolated demo database. These scripts upload synthetic files and expect the original seeded applications. For Compose, set `$env:M3_PORT = '18091'` before startup and use a separate project name. Enable demo seeding as above, leave Gemini disabled and keep the same `DEMO_USER_PASSWORD` in the test shell. The browser test starts its own frontend on port 5191.

Run once in order from the repository root with Node.js 22 and Playwright Chromium installed.

```powershell
npm.cmd ci --prefix frontend
npm.cmd ci --prefix frontend/smoke
node frontend/smoke/m3-demo.cjs
node frontend/smoke/m3-duplicate.cjs
node frontend/smoke/m3-view.cjs
node frontend/smoke/m3-evidence.cjs
```

The browser saves captures under `frontend/smoke/artifacts/day10`. The advisory capture uses a simulated browser response. The mismatch and duplicate captures use the local API.

## Restart checks

Run `pwsh -File docs/m3/test-restart.ps1` after packaging. It uses a unique temporary Compose project, checks a synthetic failed analysis and an upload marker across database and backend restarts, then removes only that test project and its volumes. For the regular demo, `docker compose -f compose.m3.yaml down` retains named volumes. Recreate the backend after replacing the JAR.
