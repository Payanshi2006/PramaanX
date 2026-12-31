const assert = require('node:assert/strict');
const path = require('node:path');
const fs = require('node:fs');
const { connect, api, pack } = require('./m3-demo.cjs');

async function verifyEvidence() {
  const { request, token, first, second } = await connect();
  const expected = new Map();
  for (const id of [first, second]) {
    for (const doc of await request('/applications/' + id + '/documents')) {
      const file = doc.originalFilename;
      assert.ok(['affiliation.pdf', 'land_mismatch.pdf', 'renamed_copy.pdf'].includes(file));
      expected.set(doc.id, fs.readFileSync(path.join(pack, file)));
    }
  }
  assert.equal(expected.size, 3);
  const findings = await request('/anomalies/' + first);
  assert.equal(findings.length, 2);
  const seen = new Set();
  const headers = { Authorization: 'Bearer ' + token };
  for (const row of findings) {
    assert.equal(row.documents.length, 2);
    const [a, b] = row.documents;
    const link = (doc, version) => api + '/anomalies/' + row.id + '/documents/' + doc + '/versions/' + version;
    for (const { documentId, versionId } of row.documents) {
      const response = await fetch(link(documentId, versionId), { headers });
      assert.equal(response.status, 200);
      assert.match(response.headers.get('content-type'), /application\/pdf/);
      assert.ok(Buffer.from(await response.arrayBuffer()).equals(expected.get(documentId)));
      seen.add(documentId);
    }
    assert.equal((await fetch(link(a.documentId, b.versionId), { headers })).status, 404);
    assert.equal((await fetch(link(a.documentId, a.versionId))).status, 401);
  }
  assert.equal(seen.size, 3);
  console.log('PASS: four evidence links, three source PDFs, swapped IDs and anonymous access rejected');
}

verifyEvidence().catch(error => { console.error(error.message); process.exitCode = 1; });
