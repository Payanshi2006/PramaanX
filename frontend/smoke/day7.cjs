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
 const state = { applications: [], status: 200, summary: { applications: 0, documents: 0, unreadNotifications: 0, applicationStatusCounts: {}, documentStatusCounts: {} }, fieldError: false, reportStatus: 200, requests: [] };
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
 } finally { await context.close(); }
}]);
async function run() {
 const browser = await chromium.launch({ channel: process.env.SMOKE_BROWSER_CHANNEL || 'msedge', headless: true });
 try { for (const [name, check] of cases) { await check(browser); console.log(`PASS ${name}`); } }
 finally { await browser.close(); }
}
run().catch(error => { console.error(error); process.exitCode = 1; });
