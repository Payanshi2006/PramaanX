// Fixture API smoke checks; no live accounts, database, or external services are used.
const { chromium } = require('playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const base = process.env.SMOKE_BASE_URL || 'http://127.0.0.1:5179';
const apiOrigin = process.env.SMOKE_API_ORIGIN || 'http://localhost:8080';
const cases = [];
async function fixture(browser, { role = 'OFFICER', width = 1440 } = {}) {
 const context = await browser.newContext({ viewport: { width, height: 1000 } });
 await context.addInitScript(() => sessionStorage.setItem('pramaanx.auth.v1', JSON.stringify({ token: 'smoke-token', expiresAt: Date.now() + 180000 })));
 const state = { applications: [], status: 200, summary: { applications: 0, documents: 0, unreadNotifications: 0, applicationStatusCounts: {}, documentStatusCounts: {} }, reportStatus: 200, reportFile: 'day7-zero.pdf', requests: [] };
 await context.route(`${apiOrigin}/api/**`, async route => {
  const request = route.request(); const endpoint = new URL(request.url()).pathname;
  const headers = { 'access-control-allow-origin': base, 'access-control-allow-headers': 'authorization,content-type,accept', 'access-control-allow-methods': 'GET,POST,OPTIONS' };
  if (request.method() === 'OPTIONS') return route.fulfill({ status: 204, headers });
  assert.equal(request.headers().authorization, 'Bearer smoke-token');
  state.requests.push(endpoint);
  const reply = (data, status = 200) => route.fulfill({ status, headers, json: { success: status < 400, message: status < 400 ? 'Success' : 'Request failed', data } });
  const emptyPage = { content: [], page: 0, size: 20, totalElements: 0, hasNext: false };
  if (endpoint === '/api/auth/me') return reply({ id: 1, fullName: 'Smoke Reviewer', email: 'smoke@example.edu', role });
  if (endpoint === '/api/notifications') return reply({ notifications: emptyPage, unreadCount: 0 });
  if (endpoint === '/api/applications' && request.method() === 'POST') return reply({ title: 'This title is already in use.' }, 400);
  if (endpoint === '/api/applications') return reply(state.applications, state.status);
  if (endpoint === '/api/applications/11') return reply(state.applications[0], state.status);
  if (endpoint === '/api/institutions') return reply([{ id: 7, name: 'Example Institute' }]);
  if (endpoint === '/api/dashboard/summary') return reply(state.summary);
  if (endpoint === '/api/document-types') return reply([]);
  if (endpoint.endsWith('/documents')) return reply([]);
  if (endpoint === '/api/audit/11') return reply(emptyPage);
  if (endpoint === '/api/compliance/11') return reply({ applicationId: 11, summary: {}, items: [] });
  if (endpoint === '/api/anomalies/11') return reply([]);
  if (endpoint === '/api/anomalies/11/summary') return reply({ total: 0, bySeverity: { HIGH: 0, MEDIUM: 0, LOW: 0 }, byStatus: { OPEN: 0, IN_REVIEW: 0, RESOLVED: 0 } });
  if (endpoint === '/api/reports/11') {
   if (state.reportStatus !== 200) return reply(null, state.reportStatus);
   return route.fulfill({ headers: { ...headers, 'content-type': 'application/pdf' }, body: fs.readFileSync(path.resolve(__dirname, '../../backend/target/report-samples', state.reportFile)) });
  }
  return reply(null, 404);
 });
 const page = await context.newPage(); page.setDefaultTimeout(15000);
 const errors = []; page.on('pageerror', error => errors.push(error.message));
 return { context, page, state, errors };
}
cases.push(['401 clears session and redirects with return path', async browser => {
 const { context, page, state } = await fixture(browser);
 try {
  state.status = 401; await page.goto(`${base}/applications?q=renewal`);
  await page.getByRole('heading', { name: 'Sign in to PramaanX' }).waitFor();
  assert.match(await page.getByRole('status').innerText(), /session has expired/i);
  assert.equal(await page.evaluate(() => sessionStorage.getItem('pramaanx.auth.v1')), null);
  assert.equal(new URL(page.url()).pathname, '/login');
  assert.equal(await page.evaluate(() => history.state.usr.from), '/applications?q=renewal');
 } finally { await context.close(); }
}]);
const application = { id: 11, title: 'Annual renewal', institutionId: 7, institutionName: 'Example Institute', academicYear: '2026-2027', status: 'UNDER_REVIEW' };
cases.push(['empty workspace screens and application panels', async browser => {
 const { context, page, state, errors } = await fixture(browser);
 try {
  await page.goto(`${base}/applications`);await page.getByRole('heading', { name: 'No applications yet' }).waitFor();
  await page.goto(`${base}/`);await page.getByText('No applications in your accessible workspace yet.').waitFor();
  await page.getByRole('button', { name: /^Notifications/ }).click();await page.getByText('No notifications yet.').waitFor();
  await page.goto(`${base}/reports`);await page.getByRole('heading', { name: 'No applications to report on' }).waitFor();
  state.applications = [application];
  await page.goto(`${base}/applications/11?tab=documents`);await page.getByText('No documents uploaded yet.').waitFor();
  await page.goto(`${base}/applications/11?tab=audit`);await page.getByRole('heading', { name: 'No audit events yet' }).waitFor();
  await page.goto(`${base}/applications/11?tab=compliance`);await page.getByRole('heading', { name: 'No evaluations recorded' }).waitFor();
  await page.goto(`${base}/applications/11?tab=anomalies`);await page.getByText('No findings recorded.').waitFor();
  assert.deepEqual(errors, []);
 } finally { await context.close(); }
}]);
cases.push(['dashboard count display and invalid summary retry', async browser => {
 const { context, page, state, errors } = await fixture(browser);
 try {
  state.summary = { applications: 4, documents: 2, unreadNotifications: 0, applicationStatusCounts: { DRAFT: 1, UNDER_REVIEW: 2, APPROVED: 1 }, documentStatusCounts: { UPLOADED: 2 } };
  await page.goto(`${base}/`);await page.getByRole('img', { name: /Under review: 2/i }).waitFor();
  await page.getByText('View status counts', { exact: true }).click();
  const table = page.getByRole('table');assert.match(await table.innerText(), /Under review\s+2/);
  assert.match(await page.locator('.stat-value').first().innerText(), /^4$/);
  state.summary.applications = 8;await page.getByRole('button', { name: 'Refresh dashboard' }).click();
  await page.getByRole('heading', { name: 'Dashboard unavailable' }).waitFor();
  state.summary.applications = 4;await page.getByRole('button', { name: 'Try again: Dashboard unavailable' }).click();
  await page.getByRole('img', { name: /Under review: 2/i }).waitFor();assert.deepEqual(errors, []);
 } finally { await context.close(); }
}]);
cases.push(['mobile tables scroll inside the page at 320 and 390 pixels', async browser => {
 for (const width of [320, 390]) {
  const { context, page, state, errors } = await fixture(browser, { width });
  try {
   state.applications = [{ ...application, title: 'LongTitle'.repeat(30), institutionName: 'Institution'.repeat(30) }];
   await page.goto(`${base}/applications`);const region = page.getByRole('region', { name: 'Applications table' });await region.waitFor();
   assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), true);
   assert.equal(await region.evaluate(el => el.scrollWidth > el.clientWidth), true);
   await region.focus();await page.keyboard.press('ArrowRight');
   await page.waitForFunction(() => document.querySelector('.application-table-region').scrollLeft > 0);
   await page.screenshot({ path: path.join(artifacts, `mobile-${width}.png`), fullPage: true });assert.deepEqual(errors, []);
  } finally { await context.close(); }
 }
}]);
cases.push(['inline validation associates error text and focuses server rejected field', async browser => {
 const { context, page, errors } = await fixture(browser);
 try {
  await page.goto(`${base}/applications`);await page.getByRole('button', { name: 'Create application', exact: true }).click();
  await page.getByRole('button', { name: 'Create draft' }).click();
  const title = page.getByLabel('Application title');assert.equal(await title.getAttribute('aria-invalid'), 'true');
  assert.equal(await title.evaluate(el => document.activeElement === el), true);
  await title.fill('Annual renewal');await page.getByLabel('Institution', { exact: true }).selectOption('7');await page.getByLabel('Academic year', { exact: true }).fill('2026-2027');
  await page.getByRole('button', { name: 'Create draft' }).click();await page.getByText('This title is already in use.').waitFor();
  await page.waitForFunction(() => document.activeElement?.id === 'title');
  assert.equal(await title.getAttribute('aria-describedby'), 'title-error');
  await page.getByRole('button', { name: 'Close create application' }).click();assert.deepEqual(errors, []);
 } finally { await context.close(); }
}]);
cases.push(['report links, filtered empty state, missing route and access errors', async browser => {
 const { context, page, state, errors } = await fixture(browser);
 try {
  state.applications = [application];await page.goto(`${base}/reports`);
  await page.getByRole('link', { name: 'Open report workspace for Annual renewal (#11)' }).click();await page.getByRole('heading', { name: 'Annual renewal', exact: true }).waitFor();
  await page.goto(`${base}/applications?q=missing`);await page.getByRole('button', { name: 'Show all applications' }).click();await page.getByRole('region', { name: 'Applications table' }).waitFor();
  await page.goto(`${base}/missing-route`);await page.getByRole('link', { name: 'Back to overview' }).click();await page.getByRole('heading', { name: 'Application status', exact: true }).waitFor();
  state.status = 403;await page.goto(`${base}/applications`);await page.getByText('You do not have permission to access this record.').waitFor();
  assert.equal(new URL(page.url()).pathname, '/applications');
  state.status = 404;await page.goto(`${base}/applications/11`);await page.getByRole('heading', { name: 'Application not found' }).waitFor();assert.deepEqual(errors, []);
  state.status = 500;await page.goto(`${base}/applications`);await page.getByRole('heading', { name: 'Applications could not be loaded' }).waitFor();
  state.status = 200;await page.getByRole('button', { name: 'Try again: Applications could not be loaded' }).click();await page.getByRole('region', { name: 'Applications table' }).waitFor();
 } finally { await context.close(); }
}]);
cases.push(['real zero and flagged PDF fixtures export with failure retry', async browser => {
 const { context, page, state, errors } = await fixture(browser);
 try {
  state.applications = [application];await page.goto(`${base}/applications/11`);
  const button = page.getByRole('button', { name: 'Export PDF report for application 11' });
  state.reportStatus = 500;await button.click();await page.getByText('Report export failed. Please try again.').waitFor();
  state.reportStatus = 200;
  for (const file of ['day7-zero.pdf', 'day7-flags.pdf']) {
   state.reportFile = file;const wait = page.waitForEvent('download');await button.click();const download = await wait;
   await download.saveAs(path.join(artifacts, file));assert.equal(download.suggestedFilename(), 'pramaanx-application-11.pdf');
   assert.equal(fs.readFileSync(path.join(artifacts, file)).subarray(0, 5).toString(), '%PDF-');
  }
  await page.screenshot({ path: path.join(artifacts, 'reviewer.png'), fullPage: true });assert.deepEqual(errors, []);
 } finally { await context.close(); }
 const institution = await fixture(browser, { role: 'INSTITUTION' });
 try { institution.state.applications = [application];await institution.page.goto(`${base}/applications/11`);await institution.page.getByRole('heading', { name: 'Annual renewal', exact: true }).waitFor();assert.equal(await institution.page.getByRole('button', { name: /Export PDF report/ }).count(), 0); }
 finally { await institution.context.close(); }
}]);
const artifacts = path.resolve(__dirname, 'artifacts');fs.mkdirSync(artifacts, { recursive: true });
async function run() {
 const browser = await chromium.launch({ channel: process.env.SMOKE_BROWSER_CHANNEL || 'msedge', headless: true });
 try { for (const [name, check] of cases) { await check(browser); console.log(`PASS ${name}`); } }
 finally { await browser.close(); }
}
run().catch(error => { console.error(error); process.exitCode = 1; });
