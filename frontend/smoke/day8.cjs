// Tests real Nginx routing/proxying against a synthetic API. Docker is the default runner.
// SMOKE_NGINX_BIN selects portable native Nginx when container execution is unavailable.
const { chromium } = require('playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const http = require('node:http');
const net = require('node:net');
const { spawn, spawnSync } = require('node:child_process');
const root = path.resolve(__dirname, '../..');
const frontend = path.join(root, 'frontend');
const artifacts = path.join(__dirname, 'artifacts/day8');fs.mkdirSync(artifacts, { recursive: true });
const app = { id: 11, title: 'Annual approval renewal', institutionId: 7, institutionName: 'Example Institute of Technology', academicYear: '2026-2027', status: 'UNDER_REVIEW', description: 'Synthetic review workspace. Findings support a human decision.', createdAt: '2026-01-01T10:00:00Z' };
const pageOf = content => ({ content, page: 0, size: 20, totalElements: content.length, hasNext: false });
const pause = ms => new Promise(resolve => setTimeout(resolve, ms));
function command(program, args, options = {}) {
 const result = spawnSync(program, args, { encoding: 'utf8', windowsHide: true, ...options });
 if (result.error || result.status !== 0) throw new Error(result.error?.message || result.stderr || result.stdout || `${program} failed`);
 // The Docker build streams logs to the parent, so it has no captured stdout.
 return result.stdout?.trim() ?? '';
}
async function freePort() { const socket = net.createServer();await new Promise(resolve => socket.listen(0, '127.0.0.1', resolve));const port = socket.address().port;await new Promise(resolve => socket.close(resolve));return port; }
async function checkContrast(page, selector) {
 const ratios = await page.locator(selector).evaluateAll(elements => {
  const rgb = value => (value.match(/[\d.]+/g) || []).slice(0, 3).map(Number);
  const luminance = values => values.map(x => { x /= 255;return x <= .04045 ? x / 12.92 : ((x + .055) / 1.055) ** 2.4; }).reduce((sum, x, i) => sum + x * [.2126, .7152, .0722][i], 0);
  return elements.map(el => {
   let ancestor = el, bg;
   while (ancestor) { const color = getComputedStyle(ancestor).backgroundColor;if (color !== 'rgba(0, 0, 0, 0)' && color !== 'transparent') { bg = color;break; } ancestor = ancestor.parentElement; }
   const a = luminance(rgb(getComputedStyle(el).color)), b = luminance(rgb(bg || 'rgb(255,255,255)'));
   return { text: el.textContent.trim().slice(0, 40), colors: `${getComputedStyle(el).color} on ${bg}`, ratio: (Math.max(a, b) + .05) / (Math.min(a, b) + .05) };
  });
 });
 for (const item of ratios) assert.ok(item.ratio >= 4.5, `${item.text}: contrast ${item.ratio.toFixed(2)} below 4.5 (${item.colors})`);
}
async function main() {
 const native = process.env.SMOKE_NGINX_BIN;
 if (!native) command('docker', ['version', '--format', '{{.Server.Version}}']);
 for (const name of ['day7-zero.pdf', 'day7-flags.pdf']) assert.ok(fs.existsSync(path.join(root, 'backend/target/report-samples', name)), 'Run backend report tests first');
 const server = http.createServer(async (request, response) => {
  const chunks = [];for await (const chunk of request) chunks.push(chunk);const body = Buffer.concat(chunks);
  const endpoint = new URL(request.url, 'http://fixture').pathname;
  const reply = (data, status = 200) => { response.writeHead(status, { 'content-type': 'application/json', 'cache-control': 'no-store' });response.end(JSON.stringify({ success: status < 400, message: status < 400 ? 'Success' : 'Fixture API error', data })); };
  if (endpoint === '/api/_echo') return reply({ url: request.url, method: request.method, authorization: request.headers.authorization, type: request.headers['content-type'], bytes: body.length, hasFile: body.includes(Buffer.from('fixture.pdf')) });
  if (endpoint.startsWith('/api/_status/')) return reply(null, Number(endpoint.split('/').at(-1)));
  if (endpoint === '/api/auth/me') return reply({ id: 1, fullName: 'Demo Reviewer', email: 'reviewer@example.test', role: 'OFFICER' });
  if (endpoint === '/api/notifications') return reply({ notifications: pageOf([]), unreadCount: 2 });
  if (endpoint === '/api/dashboard/summary') return reply({ applications: 12, documents: 28, unreadNotifications: 2, applicationStatusCounts: { DRAFT: 3, SUBMITTED: 2, UNDER_REVIEW: 4, APPROVED: 2, REJECTED: 1 }, documentStatusCounts: { UPLOADED: 8, EXTRACTED: 20 } });
  if (endpoint === '/api/applications') return reply([app]);
  if (endpoint === '/api/applications/11') return reply(app);
  if (endpoint === '/api/document-types' || endpoint.endsWith('/documents')) return reply([]);
  if (endpoint === '/api/audit/11') return reply(pageOf([{ id: 7, action: 'DOCUMENT_UPLOADED', summary: 'Uploaded synthetic NOC (version 1)', actorName: 'Demo Institution', createdAt: '2026-01-01T10:00:00Z' }]));
  if (endpoint.includes('manual-review')) return reply({ content: [], totalElements: 0, items: [], total: 0 });
  if (endpoint.startsWith('/api/reports/')) { response.writeHead(200, { 'content-type': 'application/pdf', 'content-disposition': 'attachment; filename="fixture.pdf"', 'cache-control': 'no-store' });return response.end(fs.readFileSync(path.join(root, 'backend/target/report-samples/day7-flags.pdf'))); }
  return reply(null, 404);
 });
 await new Promise(resolve => server.listen(0, native ? '127.0.0.1' : '0.0.0.0', resolve));
 const apiPort = server.address().port;
 let container, child, browser;
 const nginxPort = await freePort();let base;
 try {
  if (native) {
   assert.ok(fs.existsSync(path.join(frontend, 'dist/index.html')), 'Run VITE_API_BASE_URL=/api npm run build first');
   const slash = value => value.replaceAll('\\', '/');
   let site = fs.readFileSync(path.join(frontend, 'nginx/default.conf.template'), 'utf8')
    .replaceAll('${BACKEND_HOST}', '127.0.0.1').replaceAll('${BACKEND_PORT}', String(apiPort))
    .replace('listen 8080;', `listen 127.0.0.1:${nginxPort};`).replace('root /usr/share/nginx/html;', `root "${slash(path.join(frontend, 'dist'))}";`);
   const sitePath = path.join(artifacts, 'site.conf');fs.writeFileSync(sitePath, site);
   const prefix = slash(artifacts) + '/';
   let config = fs.readFileSync(path.join(frontend, 'nginx/nginx.conf'), 'utf8')
    .replace('pid /tmp/nginx.pid;', `pid "${prefix}nginx.pid";`)
    .replace('/dev/stderr', `"${prefix}nginx-error.log"`).replace('/dev/stdout', `"${prefix}nginx-access.log"`)
    .replace('/etc/nginx/mime.types', `"${slash(path.join(path.dirname(native), 'conf/mime.types'))}"`)
    .replace('/etc/nginx/conf.d/*.conf', `"${slash(sitePath)}"`)
    .replaceAll(/\/tmp\/(\w+)/g, (_, name) => `"${prefix}${name}"`);
   const configPath = path.join(artifacts, 'nginx.conf');fs.writeFileSync(configPath, config);
   fs.mkdirSync(path.join(artifacts, 'logs'), { recursive: true });
   command(native, ['-p', prefix, '-c', configPath, '-t']);
   child = spawn(native, ['-p', prefix, '-c', configPath, '-g', 'daemon off;'], { windowsHide: true, stdio: 'ignore' });
   base = `http://127.0.0.1:${nginxPort}`;
  } else {
   command('docker', ['build', '-t', 'pramaanx-ui-smoke:day8', frontend], { stdio: 'inherit' });
   container = `pramaanx-ui-smoke-${process.pid}`;
   command('docker', ['run', '-d', '--name', container, '--add-host=host.docker.internal:host-gateway', '-p', '127.0.0.1::8080', '-e', 'BACKEND_HOST=host.docker.internal', '-e', `BACKEND_PORT=${apiPort}`, '--cap-drop=ALL', '--security-opt=no-new-privileges:true', 'pramaanx-ui-smoke:day8']);
   base = 'http://' + command('docker', ['port', container, '8080']).split(/\r?\n/)[0];
  }
  let ready = false;for (let i = 0; i < 60; i++) { try { ready = (await fetch(base + '/healthz')).ok; } catch { /* wait for startup */ } if (ready) break;await pause(250); }
  assert.ok(ready, 'Nginx did not become healthy');
  for (const route of ['/login', '/register', '/reports', '/applications/11?tab=audit']) { const response = await fetch(base + route);assert.equal(response.status, 200);assert.match(await response.text(), /<div id="root">/); }
  assert.equal((await fetch(base + '/assets/not-a-real-chunk.js')).status, 404);
  assert.equal((await fetch(base + '/.env')).status, 403);
  for (const status of [401, 403, 404, 500]) { const response = await fetch(base + '/api/_status/' + status);assert.equal(response.status, status);assert.match(response.headers.get('content-type'), /json/); }
  let response = await fetch(base + '/api/_echo?flag=3', { headers: { Authorization: 'Bearer fixture-token' } });let payload = (await response.json()).data;
  assert.equal(payload.url, '/api/_echo?flag=3');assert.equal(payload.authorization, 'Bearer fixture-token');
  const form = new FormData();form.append('file', new Blob(['synthetic-document']), 'fixture.pdf');
  response = await fetch(base + '/api/_echo', { method: 'POST', body: form });payload = (await response.json()).data;
  assert.equal(payload.method, 'POST');assert.equal(payload.hasFile, true);assert.match(payload.type, /multipart\/form-data; boundary=/);
  response = await fetch(base + '/api/reports/11');assert.match(response.headers.get('content-disposition'), /attachment/);assert.equal(Buffer.from(await response.arrayBuffer()).subarray(0, 5).toString(), '%PDF-');
  response = await fetch(base + '/api/_echo', { method: 'POST', body: new Uint8Array(13 * 1024 * 1024) });assert.equal(response.status, 413);
  const shell = await fetch(base + '/index.html');assert.match(shell.headers.get('cache-control'), /no-cache/);assert.equal(shell.headers.get('x-content-type-options'), 'nosniff');
  console.log(`PASS ${native ? 'native Nginx' : 'Docker Nginx'} deep links, missing assets, JSON errors, token/query forwarding, multipart, binary PDF and upload limit`);
  browser = await chromium.launch({ channel: process.env.SMOKE_BROWSER_CHANNEL || 'msedge', headless: true });
  for (const colorScheme of ['light', 'dark']) {
   const context = await browser.newContext({ colorScheme, reducedMotion: 'reduce', viewport: { width: 1440, height: 1000 } });
   await context.addInitScript(() => sessionStorage.setItem('pramaanx.auth.v1', JSON.stringify({ token: 'fixture-token', expiresAt: Date.now() + 180000 })));
   const page = await context.newPage();page.setDefaultTimeout(15000);const errors = [];page.on('pageerror', error => errors.push(error.message));
   await page.goto(base);await page.getByRole('img', { name: /Under review: 4/i }).waitFor();
   const boxes = await page.locator('.metric-card').evaluateAll(cards => cards.map(card => ({ y: card.getBoundingClientRect().y, height: card.getBoundingClientRect().height })));
   assert.equal(new Set(boxes.map(box => box.y)).size, 1);assert.equal(new Set(boxes.map(box => box.height)).size, 1);
   await checkContrast(page, '.metric-label, .brand-accent, .page-heading .text-secondary');
   await page.screenshot({ path: path.join(artifacts, `dashboard-${colorScheme}.png`), fullPage: true });
   await page.goto(base + '/applications/11?tab=audit');await page.getByRole('heading', { name: 'Audit timeline' }).waitFor();
   await page.reload();await page.getByRole('tab', { name: 'Audit timeline' }).waitFor();assert.equal(await page.getByRole('tab', { name: 'Audit timeline' }).getAttribute('aria-selected'), 'true');
   await page.getByRole('tab', { name: 'Audit timeline' }).focus();await page.keyboard.press('Home');await page.getByRole('heading', { name: 'Application workspace' }).waitFor();
   await page.getByRole('tab', { name: 'Audit timeline' }).click();await page.getByRole('heading', { name: 'Audit timeline' }).waitFor();
   await checkContrast(page, '.application-tabs [role="tab"]');
   await page.screenshot({ path: path.join(artifacts, `application-${colorScheme}.png`), fullPage: true });
   await page.setViewportSize({ width: 390, height: 844 });await page.getByRole('tab', { name: 'Audit timeline' }).focus();await page.keyboard.press('Home');
   await page.waitForFunction(() => document.getElementById('tab-overview').getAttribute('aria-selected') === 'true');
   assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), true);
   await page.screenshot({ path: path.join(artifacts, `mobile-${colorScheme}.png`), fullPage: true });
   await page.setViewportSize({ width: 1440, height: 1000 });await page.emulateMedia({ media: 'print' });
   assert.equal(await page.locator('.topbar').isVisible(), false);assert.equal(await page.getByRole('heading', { name: 'Annual approval renewal', exact: true }).isVisible(), true);
   assert.equal(await page.locator('body').evaluate(el => getComputedStyle(el).backgroundColor), 'rgb(255, 255, 255)');
   await page.pdf({ path: path.join(artifacts, `workspace-print-${colorScheme}.pdf`), format: 'A4' });assert.deepEqual(errors, []);
   await context.close();
   const publicContext = await browser.newContext({ colorScheme, reducedMotion: 'reduce', viewport: { width: 1440, height: 1000 } });
   const publicPage = await publicContext.newPage();await publicPage.goto(base + '/register');await publicPage.getByRole('heading', { name: 'Create your institution account' }).waitFor();
   await checkContrast(publicPage, '.form-label');await publicPage.screenshot({ path: path.join(artifacts, `register-${colorScheme}.png`), fullPage: true });await publicContext.close();
  }
  console.log('PASS built UI via same-origin proxy: light/dark alignment and measured text contrast, auth forms, deep-link reload, tab keyboard navigation, 390px and print');
 } finally {
  if (browser) await browser.close();
  if (container) { try { command('docker', ['rm', '-f', container]); } catch { console.warn('Check Docker for leftover smoke container: ' + container); } }
  if (native && child) { try { command(native, ['-p', artifacts.replaceAll('\\', '/') + '/', '-c', path.join(artifacts, 'nginx.conf'), '-s', 'quit']); } catch { child.kill(); } }
  await new Promise(resolve => server.close(resolve));
 }
}
main().catch(error => { console.error(error);process.exitCode = 1; });
