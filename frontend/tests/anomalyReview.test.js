import test from 'node:test';
import assert from 'node:assert/strict';
import { analysisMessage, comparisonValues, explainFinding } from '../src/utils/anomalyReview.js';

test('no eligible pairs is distinct from a completed comparison', () => {
  const text = analysisMessage({ pairsChecked: 0, newFindings: 0, skipped: 1 });
  assert.match(text, /No comparison ran/);
  assert.match(text, /1 document skipped/);
  assert.doesNotMatch(text, /new findings|AI/);
});

test('AI failures preserve the local result without claiming any finding was saved', () => {
  const result = { pairsChecked: 1, newFindings: 0, skipped: 0 };
  const message = analysisMessage({ ...result, aiFailures: 1 });
  assert.match(message, /1 advisory AI check failed/);
  assert.match(message, /Local checks completed/);
  assert.doesNotMatch(message, /saved|clean|approved/i);
  assert.equal(analysisMessage({ ...result, newFindings: 1 }), '1 document pair checked. 1 new finding.');
});

test('values follow evidence IDs even when document order is reversed', () => {
  const row = { documents: [{ versionId: 2 }, { versionId: 1 }],
    evidence: JSON.stringify({ leftVersionId: 1, rightVersionId: 2, left: '***12', right: 'private' }) };
  const [expected, found] = comparisonValues(row);
  for (const evidence of [JSON.parse(row.evidence), JSON.stringify(row.evidence)]) {
    assert.deepEqual(comparisonValues({ ...row, evidence }), [expected, found]);
  }
  assert.deepEqual([expected.label, found.label], ['Document A', 'Document B']);
  assert.deepEqual(comparisonValues({ ...row, advisory: true }).map(item => item.label),
    ['Reference document', 'Document under review']);
  assert.equal(expected.doc.versionId, 1);
  assert.equal(expected.value, '***12');
  assert.equal(found.value, 'Hidden');
  assert.deepEqual(comparisonValues({ evidence: '{' }), []);
  assert.deepEqual(comparisonValues({ ...row, type: 'EXACT_DUPLICATE' }), []);
});

test('explanations distinguish missing, unreadable and mismatched identifiers', () => {
  const field = 'registration_id';
  assert.match(explainFinding({ field, type: 'MISMATCH' }), /leading zeros/);
  assert.match(explainFinding({ field, type: 'MISSING' }), /missing/);
  assert.match(explainFinding({ field, type: 'UNREADABLE' }), /original document/);
});
