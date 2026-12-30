const { chromium } = require('playwright');
const { api, connect } = require('./m3-demo.cjs');
const path = require('node:path');
const assert = require('node:assert/strict');

async function demo() {
  const { first, second, token, request } = await connect();
  const { createServer } = await import('vite');
  process.env.VITE_API_BASE_URL = '/api';
  const server = await createServer({
    root: path.resolve(__dirname, '..'),
    server: { host: '127.0.0.1', port: 5191, strictPort: true, proxy: { '/api': new URL(api).origin } },
  });
  let browser;
  try {
    await server.listen();
    browser = await chromium.launch({ channel: 'chromium', headless: true });
    const page = await browser.newPage({ viewport: { width: 1440, height: 980 }, reducedMotion: 'reduce' });
    await page.addInitScript(value => sessionStorage.setItem('pramaanx.auth.v1',
      JSON.stringify({ token: value, expiresAt: Date.now() + 300000 })), token);
    const panel = page.getByRole('region', { name: 'Document anomalies' });
    const capture = async (selector, name) => {
      await selector.screenshot({ path: path.resolve(__dirname, 'artifacts/day10', name + '.png'), animations: 'disabled' });
    };
    const open = async id => {
      await page.goto('http://127.0.0.1:5191/applications/' + id + '?tab=anomalies');
      await panel.locator('article').first().waitFor();
    };
    await open(first);
    await panel.getByText(/Registration ID differs/).waitFor();
    await panel.getByText('Document A', { exact: true }).waitFor();
    assert.equal(await panel.getByText(/Advisory AI/).count(), 0);
    await capture(panel, 'comparison');
    await open(second);
    await panel.getByText(/Exact duplicate/).waitFor();
    await capture(panel, 'duplicate');

    // Exercise advisory rendering only. No provider calls or writes to review history.
    const rows = await request('/anomalies/' + first);
    const mismatch = rows.find(row => row.type === 'MISMATCH');
    assert.ok(mismatch);
    await page.route('**/api/anomalies/' + first, route => route.fulfill({
      json: { success: true, data: rows.map(row => row.id === mismatch.id ? { ...row, advisory: true } : row) },
    }));
    await open(first);
    const badge = 'Advisory AI · verify manually';
    const advisory = panel.locator('article').filter({ hasText: badge });
    await advisory.getByText(badge, { exact: true }).waitFor();
    await advisory.getByRole('button', { name: /Review finding/ }).click();
    const dialog = page.getByRole('dialog');
    await dialog.getByText(badge, { exact: true }).waitFor();
    await dialog.getByText('Reference document', { exact: true }).waitFor();
    assert.equal(await dialog.getByRole('button', { name: 'Save review' }).isDisabled(), true);
    await dialog.evaluate(el => {
      const note = document.createElement('p');
      note.textContent = 'Demo fixture · simulated advisory response';
      note.className = 'small text-secondary';
      el.prepend(note);
    });
    await capture(dialog, 'advisory-fixture');
    console.log('PASS: live comparison and duplicate panels, simulated advisory list and dialog');
  } finally {
    await browser?.close();
    await server.close();
  }
}

demo().catch(error => { console.error(error.message); process.exitCode = 1; });
