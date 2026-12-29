# PramaanX user guide — Day 8

All images below use synthetic fixture records. They demonstrate UI behaviour; the institution, counts, accounts and findings are not real review data.

## 1. Open the workspace and sign in

For the Docker configuration, open `http://localhost:8088`. Local Vite development normally uses port 5173. Register an institution account or sign in with an existing account. Officer/Admin access must come from the authorised backend provisioning workflow.

The interface follows your system/browser light or dark preference. A failed API connection is shown as an error, not a successful registration. In Docker, inspect the backend service when `/api` is unavailable.

![Institution registration in system dark mode](images/day8/register-dark.png)

## 2. Inspect your dashboard

Counts reflect the records the server allows your account to access. Cards show applications, documents, under-review applications and unread notifications. The chart includes a count table and links into filtered application lists. Refresh requests updated server data.

![Light dashboard with aligned count cards and status chart](images/day8/dashboard-light.png)

![The same synthetic dashboard in system dark mode](images/day8/dashboard-dark.png)

## 3. Open an application

Use Applications to search/filter, create a draft or open an existing record. The detail screen keeps institution/year metadata, reviewer controls and all sections together. Use the section rail for Documents, Extraction review, Anomalies, Compliance, Verification history and Audit timeline. Arrow keys, Home and End navigate the section tabs. The selected tab is preserved in the URL and survives refresh.

![Application details with reviewer panel and recorded audit activity](images/day8/application-light.png)

Reviewer Approve/Reject controls are intentionally disabled while the M1 decision API integration is pending. Their presence does not mean an application decision was submitted.

## 4. Use the workspace on mobile

The section rail scrolls horizontally. Wide application tables scroll inside their own labelled region. Long titles wrap within the page; use touch or keyboard navigation to reach additional sections/columns.

![Application workspace at a 390px mobile viewport](images/day8/mobile-light.png)

## 5. Export or print results

Officer/Admin users can select **Export PDF report** from the application workspace. The report contains the saved checklist and findings, evidence references and recorded workflow status. Missing checks and zero saved anomalies are not an approval result. If export fails, retry after the API issue is resolved.

![First page of the styled synthetic flagged PDF report](images/day8/report-preview.png)

The preview is page 1 of a two-page fixture; the exported PDF contains the remaining results and reviewer section. Page numbers state the total page count.

Browser Print uses a light, ink-friendly layout and hides navigation/buttons. It prints the current section only. Use the PDF export for the complete saved checklist/findings snapshot.

## Common issues

| What you see | What to do |
| --- | --- |
| Session expired | Sign in again; the protected return path is retained. |
| Reviewer access required / 403 | Use an authorised reviewer account; frontend controls do not override backend permissions. |
| No documents/results | Upload or run the applicable workflow; an empty view is not a successful verification. |
| API unavailable / 502 | Check backend startup and DB settings; UI health alone does not prove backend health. |
| Page fails only after refresh | Check that the Nginx SPA configuration is being served. |
| Report shows manual review or advisory findings | Inspect the source/evidence; automated output supports human review. |

Deployment steps, smoke-test commands and current limitations are in [M5 Day 8 implementation notes](M5_DAY8.md).
