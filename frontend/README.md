# PramaanX frontend (M5 / Day 1)

React + Vite workspace shell using Bootstrap, Axios, React Router and Recharts.

## Run locally

Use Node.js 20.19+ or 22.12+ (Node 22 LTS recommended) and npm.

```powershell
cd frontend
npm ci
Copy-Item .env.example .env
npm run dev
```

Open http://localhost:5173. Vite uses a strict port because the backend allows
localhost:5173 and localhost:3000 through CORS. Stop another process using 5173
before starting. No backend or credentials are required to explore the shell.

```sh
npm run lint
npm test
npm run build
npm run preview
```

`preview` serves the production build locally, normally on port 4173; it is not
a production server. Actual backend calls from preview require that origin to
be allowed in backend CORS. Use the development server for API integration.

## Shared folders

| Folder | Purpose |
| --- | --- |
| `src/api` | Axios client and future API services |
| `src/components` | Navbar, Sidebar, layout and shared placeholders |
| `src/config` | Shared navigation metadata |
| `src/context` | AuthProvider and context contract |
| `src/hooks` | Shared hooks, including useAuth |
| `src/pages` | Dashboard, auth, documents, verification, compliance, reports |
| `src/styles` | Shared responsive workspace styling |
| `tests` | API configuration, token lifecycle and error-envelope tests |

## Routes and readiness

`/` displays explicitly labeled **sample data** to exercise the Recharts layout.
`/documents`, `/verification`, `/compliance`, `/reports` and `/login` show integration
placeholders. Unknown URLs show a 404 page. Navigation is usable on mobile and
desktop, with active links and a keyboard skip link.

This is a frontend foundation, not completed authentication or document processing.
No network calls run automatically, and the UI does not upload or verify files.
AuthContext always starts signed out with `status: 'not-configured'`. Implement
the real login and `/auth/me` flow before adding protected pages. Route visibility
is not authorization; the backend must enforce JWT validation and roles.

## API handoff

See [the shared API contract](../docs/api-contract.md). Configure
`VITE_API_BASE_URL` with the `/api` suffix. Import the default client from
`src/api/axiosClient.js`; call relative endpoint paths such as `/institutions`.
The shared `ApiResponse<T>` is preserved: successful payloads are at
`response.data.data`, and Axios errors retain `error.response.status` and
`error.response.data` including field validation errors. Requests time out after
15 seconds. JSON request serialization is handled by Axios.

Future authentication integration can call `setAccessToken(serverIssuedToken)`
after successful login and `setAccessToken(null)` on logout or expiration. Tokens
are kept in memory only and are lost on refresh. AuthProvider's `signOut` clears
that token; user state and login wiring are intentionally left for the auth phase.
Do not add JWTs, API keys or credentials to `VITE_*` variables.

## Deployment

Deploy `dist/` after `npm run build`. Configure the host to serve `index.html`
for client routes (for example `/documents`) so refresh and direct links work.
Vite environment values are substituted at build time; rebuild after changing
the API URL. Coordinate production API URL and allowed CORS origins with M1.
