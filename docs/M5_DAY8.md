# M5 Day 8 — Frontend container and visual polish

Branch: `feature/m5-docker-polish-day8`, based on team main `0a64b18`. The existing M3 DB/API Compose file and demo implementation are preserved.

## What changed

1. Multi-stage `frontend/Dockerfile`: Node 22 builds the locked Vite application; the final Nginx image contains static output, not Node, source, credentials or dependencies. Nginx runs as its unprivileged user on port 8080.
2. React Router deep links fall back to `index.html`. Missing assets return 404 instead of HTML. The shell is revalidated, while built assets have long cache lifetimes.
3. Same-origin `/api` requests proxy to a configured backend host/port. The `/api` prefix, query parameters, Bearer token, multipart bodies, binary PDF responses and backend error status are preserved. Proxy caching is off; upload requests are capped at 12 MiB to align with backend multipart limits. File-specific validation remains the backend's responsibility.
4. Docker context excludes `.env*`, local dependencies, tests, screenshots and build outputs. A narrow build COPY list and LF attributes keep secrets out and Linux entrypoint scripts usable from Windows checkouts.
5. Dashboard cards use equal-height columns and tabular numerals, with a two-column grid on narrow screens.
6. Application tabs use one scrollable rail with keyboard navigation and visible selected state; export action alignment is consistent.
7. Reports use a branded heading, section bands, readable evidence text, and page-of-total footers. Report data and approval semantics remain unchanged.
8. System dark preference and print styles improve text/surface contrast. Print hides navigation and controls; it prints the currently rendered section, not every tab. Use server PDF export for the complete saved-results snapshot.
9. `frontend/smoke/day8.cjs` tests the actual frontend image by default. Portable native Nginx is an explicit fallback, not a container test. A PR/manual GitHub Actions workflow is prepared to run the real container path.
10. [The user guide](M5_DAY8_USER_GUIDE.md) includes six screenshots of synthetic data.

## Run the team's stack with the frontend

Prerequisites: a working Docker engine using Linux containers, and Java 25/Maven to package the existing backend. Docker installation is outside this change.

From the project root:

```powershell
Copy-Item docs/m5-docker.env.example .env.docker
```

Edit the ignored `.env.docker`: set `DB_PASS` and a Base64-encoded random JWT key containing at least 32 bytes. Existing configured values should be preserved. Do not put either value in `VITE_*` variables or commit this file. Demo seeding defaults to disabled; follow M3's seed instructions if enabling it.

```powershell
Push-Location backend
mvn -DskipTests package
Pop-Location
docker compose --env-file .env.docker -f compose.m3.yaml -f compose.m5.yaml config --quiet
docker compose --env-file .env.docker -f compose.m3.yaml -f compose.m5.yaml up -d --build
```

Open `http://localhost:8088`. This overlay adds only `frontend` to M3's existing services; it does not create a separate backend/database stack. Change `UI_PORT` in `.env.docker` if the host port is busy. The browser calls `/api`; Nginx reaches `backend:8080` on the Compose network. No frontend CORS configuration is needed for this same-origin path. Local Vite development still uses `frontend/.env.example` and the backend's allowed origins.

Check status and stop without removing persisted data:

```powershell
docker compose --env-file .env.docker -f compose.m3.yaml -f compose.m5.yaml ps
docker compose --env-file .env.docker -f compose.m3.yaml -f compose.m5.yaml logs --tail=80 frontend backend
docker compose --env-file .env.docker -f compose.m3.yaml -f compose.m5.yaml down
```

The UI `/healthz` and Docker healthcheck mean Nginx is serving; they do not prove MySQL/API readiness. A 502 from `/api` means the upstream is unavailable: inspect the backend logs, credentials and service startup. A React route refresh returning 404 indicates the frontend Nginx configuration was not loaded.

For an existing backend container with another service name, set `BACKEND_HOST` and `BACKEND_PORT` on the frontend service. The validation script rejects invalid host characters and ports. Browser-visible `VITE_API_BASE_URL` is a build-time setting; the supplied image uses `/api`. Never use `http://backend:8080` as a browser API address.

## Automated checks

Generate PDF fixtures:

```powershell
Push-Location backend
mvn test
Pop-Location
Push-Location frontend
npm ci
npm test
npm run build
Pop-Location
Push-Location frontend/smoke
npm ci
npm run test:day8
Pop-Location
```

The Day 8 runner builds an isolated image and starts a disposable frontend container against a synthetic local HTTP API. It tests deep-link refresh, missing chunks, API 401/403/404/500 propagation, token/query forwarding, multipart upload, PDF bytes and attachment headers, size limits, light/dark layouts, selected text contrast, keyboard tabs, mobile overflow and print output. It removes its container afterward. No real accounts, external AI, real documents or production database are used. The resulting image remains in the local Docker cache.

`SMOKE_BROWSER_CHANNEL` defaults to `msedge`. CI uses Chromium installed by Playwright. Browser evidence goes into ignored `frontend/smoke/artifacts/day8/`.

If Docker is unavailable but a portable native Nginx executable is already available, the fallback requires a production build with the relative API URL:

```powershell
Push-Location frontend
$env:VITE_API_BASE_URL='/api'
npm run build
Pop-Location
$env:SMOKE_NGINX_BIN='C:\path\to\nginx.exe'
Push-Location frontend/smoke
npm run test:day8
Pop-Location
Remove-Item Env:SMOKE_NGINX_BIN
Remove-Item Env:VITE_API_BASE_URL
```

The fallback renders the checked-in Nginx configuration with temporary local paths/ports. It verifies actual Nginx and the built UI, but does not verify Linux image build, container permissions, image entrypoint integration or Compose startup. Official native Nginx distributions are listed at [nginx.org](https://nginx.org/en/download.html).

## Observed validation and limits

- Backend regression suite: **365 tests passed**, no failures/errors/skips. Targeted PDF regressions passed after checking each page's heading/footer.
- Frontend: **58 tests passed**, production build passed, and lint on changed JSX files passed.
- Native Nginx HTTP integration and built-UI light/dark/mobile/print checks passed. Selected normal text contrast is measured at a minimum 4.5:1; this is not a complete accessibility audit.
- The existing Day 7 suite passed all seven browser scenario groups against the changed UI.
- Committed entrypoint validation passed six valid/invalid host/port cases using Git Bash. Compose overlay and workflow YAML parse checks passed.
- Screenshots, both pages of the flagged PDF, the zero-findings PDF and browser print output were visually reviewed. Multipage fixtures also passed automated content and per-page header/footer assertions.
- **Actual Docker build/Compose/container execution was not run locally: Docker and WSL are not installed.** The container workflow is prepared but its CI result is not yet observed. YAML parsing is not a substitute for `docker compose config`.
- Full-project lint retains two pre-existing `set-state-in-effect` errors in `ExtractedFieldEditForm.jsx` and `FilePreviewModal.jsx`; those team components are unchanged.

Production TLS/domain setup, database migrations, report retention and final reviewer decision integration remain separate deployment/workflow tasks. The existing M3 Compose setup has its own resource/demo limitations; this frontend overlay does not change them.
