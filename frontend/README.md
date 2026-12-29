# PramaanX frontend (M5)

Current container/Nginx instructions, visual checks and limitations: [Day 8 implementation notes](../docs/M5_DAY8.md).
For illustrated usage, see the [Day 8 user guide](../docs/M5_DAY8_USER_GUIDE.md). The sections below retain the earlier day-by-day implementation history.

React + Vite frontend with Bootstrap, Axios, React Router and Recharts.
Day 2 adds working login/registration flows against M1's existing auth endpoints,
session restoration, protected navigation, logout and role-specific dashboard shells.

## Run locally

Use Node.js 20.19+ or 22.12+ and npm. Start the Spring Boot backend with its MySQL
database and JWT environment configured. Then run:

```powershell
cd frontend
npm ci
Copy-Item .env.example .env
npm run dev
```

Open http://localhost:5173. If `.env` already exists, keep your existing settings.
Vite uses a strict port to match backend CORS. The sign-in/registration screens
render without a backend; completing authentication requires the real API.

```sh
npm run lint
npm test
npm run build
npm run preview
```

## Authentication contract

| Endpoint | Frontend behavior |
| --- | --- |
| `POST /api/auth/register` | Sends fullName, email, password, role; success returns a user, then redirects to sign-in. |
| `POST /api/auth/login` | Sends email/password; expects token, tokenType, expiresInMs, user. |
| `GET /api/auth/me` | Confirms the current user and role before restoring a saved session. |

Email and full name are trimmed; email is lowercased. Passwords are sent exactly
as entered and are never persisted by the frontend. Registration follows the current
DTO limits: name <=120, email <=180 and password 8-100 characters, plus a matching
confirmation. Server validation errors are displayed beside known fields.

The backend currently permits **INSTITUTION self-registration only**. The role
selector reflects that policy. Officer/Admin accounts must be provisioned through
the team's approved backend process. Their existing accounts can use the same login.

The server-issued token and `expiresAt` are kept in per-tab `sessionStorage` under
`pramaanx.auth.v1`. If storage is blocked, the session works in memory until refresh.
No password, user profile or role is cached. Refresh calls `/auth/me` before opening
protected pages. An unavailable server keeps the workspace locked and offers retry
or a switch-account action; it does not silently trust stored data.

The API client attaches the current Bearer token to protected requests. Login and
registration omit it. A protected 401 clears the matching session; an old request's
401 cannot clear a newer session. Local expiry and Sign out also clear the session.
A normal 403 remains an authorization error. No refresh-token or server-side logout
endpoint exists in the current API; signing out clears this tab, not the JWT on the server.
Session storage is accessible to JavaScript: preserve XSS defenses, use HTTPS in
deployment, and coordinate any future HttpOnly-cookie design with M1.

## Routes and roles

`/login` and `/register` are public. All workspace routes require authentication:
`/`, `/documents`, `/verification`, `/compliance`, `/reports` and unknown workspace
URLs. A successful login returns to the requested internal path, including its query
and fragment. Signed-in users are redirected away from the auth forms.

INSTITUTION, OFFICER and ADMIN receive distinct dashboard headings, descriptions
and shortcuts based on the server-confirmed role. Metrics are still clearly labeled
**sample data**. Document processing and feature pages remain integration shells.
`ProtectedRoute` supports optional `allowedRoles` for future role-restricted pages;
no additional per-page role policy is invented here. Backend authorization remains
the source of truth, independent of frontend navigation.

## Shared folders

| Folder | Purpose |
| --- | --- |
| `src/api` | Axios transport and auth API services |
| `src/auth` | Session storage, profile checks, form validation and safe return paths |
| `src/components/auth` | Forms, layouts, route guards and session recovery |
| `src/config` | Navigation and role-specific dashboard metadata |
| `src/context`, `src/hooks` | AuthProvider and useAuth |
| `src/pages`, `src/styles` | Workspace/auth screens and responsive styles |
| `tests` | API, token lifecycle, validation, profile and dashboard unit tests |

## API and deployment handoff

See [the shared API contract](../docs/api-contract.md). Set `VITE_API_BASE_URL` with
the `/api` suffix. Successful envelopes stay at `response.data.data`; Axios errors
retain response status, message and validation fields. Requests time out after 15s.
Do not put credentials or secret keys into browser-visible `VITE_*` variables.

Deploy `dist/` and configure `index.html` fallback for client routes. Vite substitutes
environment variables at build time, so rebuild when the API URL changes. Coordinate
production CORS with M1. `npm run preview` normally uses 4173; backend calls from
preview need that origin allowed in CORS. Use the 5173 dev server for integration.

## Manual acceptance check

1. Open a protected deep link while signed out; confirm redirect to login.
2. Submit empty/invalid forms; confirm inline errors and focus on an invalid field.
3. Register an institution; confirm success returns to sign-in, not a fake session.
4. Sign in using the real backend; confirm the intended page opens.
5. Refresh; confirm `/auth/me` restores the session before workspace display.
6. Test existing Officer/Admin accounts; confirm their distinct dashboard shells.
7. Sign out, then use Back or refresh; confirm private content remains protected.
8. Test expired/invalid sessions, offline restoration and a protected 401.
9. Check 390px mobile forms, keyboard labels, duplicate-submit prevention and error states.

Automated unit tests use isolated adapters/storage. Browser acceptance can also be
run with controlled API fixtures; those checks do not replace a live MySQL/backend run.


## M5 Day 3: institution and applications

Protected routes `/institution`, `/applications` and `/applications/:applicationId`
provide institution profile creation/editing, an application list, combined search
and status filters, shareable URL state, ten-row client pagination, draft creation
and a metadata detail shell. The Institution dashboard links directly to these
screens. Known application statuses use a shared text-and-color StatusBadge;
unknown statuses remain readable and neutral.

The native create dialog traps focus, supports Escape/Cancel while idle, restores
focus when closed, and prevents duplicate submissions while saving. Forms validate
locally and preserve values with server field errors. Data loads are cancelled on
navigation, and old responses cannot replace newer screens. Empty, offline, 403,
404, loading and retry states are explicit. Lists and dialogs work on mobile;
wide tables scroll inside their own labeled keyboard-focusable region.

Important integration status: Institution/Application controllers are absent in
the inspected backend baseline. Institution requests follow the shared contract;
application fields/routes are a **proposal to confirm with M1**, documented in
[Day 3 API handoff](docs/day3-api-handoff.md). Actual persistence needs those real
endpoints. The frontend never substitutes sample applications or a fake save.
No backend modules, schema, auth policy or dependencies are changed by this work.

Day 3 acceptance: check institution add/edit and 400 field errors; combine list
search/status then refresh and open/back from details; create a valid draft and
confirm the server's ID/status; test empty institutions, missing applications,
offline retry, duplicate-click protection, dialog focus/Escape and mobile tables.
Document/extraction/verification tabs are deliberately pending later integration.


## M5 Day 4 activity workspace

Application Detail now includes keyboard-accessible Overview, Documents and Audit
timeline tabs, while preserving M3's reviewer anomaly panel. Uploads use active
server document types and M2's PDF/JPG/PNG storage/versioning flow through the new
application-scoped authenticated endpoint. File type/size checks are advisory in
the browser; the backend remains authoritative. No uploader/institution IDs come
from the browser. Upload success refreshes documents and notification counts.

Audit history is paginated, newest-first and retryable. The notification control
shows the recipient's inbox, unread count, paginated history and per-item read
actions. Marking read refreshes counts; failures preserve the previous state.
Dashboard cards/charts now request real summary counts and never fall back to sample
records. Empty, loading and unavailable states are distinct.

See the shared API contract for ownership rules, payloads and bounded pagination.
Backend JPA creates the new audit_logs and notifications tables via the existing
ddl-auto=update development setting; production migrations remain a deployment task.
Uploads through this new route are audited. Auth, extraction, analysis and review
events are not silently presented as already integrated; later owners can call
AuditService/NotificationService explicitly in their own transactions.


## M5 Day 5 consolidated integration

Application Detail now has Overview, Documents, Extraction review, Anomalies,
Compliance, Verification history and Audit timeline sections. Tab/document/audit
page state survives refresh through query parameters. Anomalies remain reviewer-only.
Upload byte progress, authenticated original-file downloads, saved version-aware
extraction review and actual source-check history/actions use existing module APIs.
Unknown/unavailable/manual-review states never become successful verification.

Dashboard validates total/status consistency, refreshes on activity/focus/visibility,
and provides an accessible status table with links into filtered application lists.
Notifications include the bell indicator, page-level read actions and contextual links.

See [Day 5 walkthrough](../docs/m5-day5-walkthrough.md) for acceptance steps and
current boundaries: compliance evaluation and structured-field correction are still
pending backend work. No successful live end-to-end claim is made without that work.
