const assert = require('node:assert/strict');
const { connect } = require('./m3-demo.cjs');

async function duplicate() {
  const { first, second, request, upload } = await connect();
  assert.equal((await request('/applications/' + second + '/documents')).length, 0);
  const copy = await upload(second, 'renamed_copy.pdf', 'AFFILIATION_LETTER');
  const duplicateRows = async id => (await request('/anomalies/' + id))
    .filter(row => row.type === 'EXACT_DUPLICATE');
  const rows = await duplicateRows(second);
  assert.equal(rows.length, 1);
  assert.equal(rows[0].severity, 'HIGH');
  assert.equal(rows[0].documents.length, 2);
  assert.ok(rows[0].documents.some(doc => doc.documentId === copy.id));
  assert.deepEqual((await duplicateRows(first)).map(row => row.id), [rows[0].id]);
  console.log('PASS: renamed PDF linked to one shared HIGH duplicate across both applications');
}

duplicate().catch(error => { console.error(error.message); process.exitCode = 1; });
