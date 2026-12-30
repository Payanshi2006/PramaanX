const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');

const api = 'http://127.0.0.1:18091/api';
const pack = path.resolve(__dirname, '../../sample-data/m3');

async function connect() {
  assert.ok(process.env.DEMO_USER_PASSWORD, 'Set DEMO_USER_PASSWORD for the isolated demo');
  let token;
  async function request(route, body) {
    const headers = token ? { Authorization: 'Bearer ' + token } : {};
    if (typeof body === 'string') headers['Content-Type'] = 'application/json';
    const response = await fetch(api + route, {
      method: body === undefined ? 'GET' : 'POST', headers, body, redirect: 'error',
    });
    const result = await response.json();
    assert.ok(response.ok && result.success, route + ' returned ' + response.status + ' ' + result.message);
    return result.data;
  }

  const auth = await request('/auth/login', JSON.stringify({
    email: 'officer@smartverify.local', password: process.env.DEMO_USER_PASSWORD,
  }));
  assert.equal(auth.user.role, 'OFFICER');
  token = auth.token;
  const apps = await request('/applications');
  const first = apps.find(app => app.title === 'Extension of Approval 2026-2027');
  const second = apps.find(app => app.title === 'New B.Tech AI & Data Science Intake 2026-2027');
  assert.ok(first && second && first.institutionId && first.institutionId === second.institutionId,
    'Use an isolated database with the demo seeder enabled');

  async function upload(id, file, type) {
    const form = new FormData();
    form.append('documentTypeCode', type);
    form.append('file', new Blob([fs.readFileSync(path.join(pack, file))], { type: 'application/pdf' }), file);
    return request('/applications/' + id + '/documents', form);
  }
  return { first: first.id, second: second.id, request, upload, token };
}

async function mismatch() {
  const { first, request, upload } = await connect();
  assert.equal((await request('/applications/' + first + '/documents')).length, 0, 'Start with empty demo documents');
  for (const [file, type] of [['affiliation.pdf', 'AFFILIATION_LETTER'], ['land_mismatch.pdf', 'LAND_CERTIFICATE']]) {
    const doc = await upload(first, file, type);
    await request('/documents/' + doc.id + '/extract', null);
  }
  const analyze = () => request('/validation/' + first + '/analyze', null);
  const summary = await analyze();
  assert.equal(summary.pairsChecked, 1);
  assert.equal(summary.newFindings, 1);
  assert.equal((await analyze()).newFindings, 0);
  const findings = await request('/anomalies/' + first);
  assert.deepEqual(findings.map(row => [row.field, row.type, row.severity, row.status]),
    [['registration_id', 'MISMATCH', 'HIGH', 'OPEN']]);
  console.log('PASS: one HIGH registration mismatch and no repeat finding');
}

module.exports = { connect, api, pack };
if (require.main === module) mismatch().catch(error => { console.error(error.message); process.exitCode = 1; });
