import test from 'node:test';
import assert from 'node:assert/strict';
import { comparisonValues, explainFinding } from '../src/utils/anomalyReview.js';

test('values follow evidence IDs even when document order is reversed', () => {
  const row = { documents: [{ versionId: 2 }, { versionId: 1 }],
    evidence: JSON.stringify({ leftVersionId: 1, rightVersionId: 2, left: '***12', right: 'private' }) };
  const [expected, found] = comparisonValues(row);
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
