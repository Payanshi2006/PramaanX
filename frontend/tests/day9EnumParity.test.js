import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { reviewStatus } from '../src/utils/reviewStatus.js';

const here = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(here, '../..');

function readJavaEnum(relativePath) {
  const source = fs.readFileSync(path.join(repoRoot, relativePath), 'utf8');
  const body = source.match(/enum\s+\w+\s*\{([\s\S]*?)\}/)?.[1] ?? '';
  return body
    .split(',')
    .map((entry) => entry.replace(/\/\/.*$/gm, '').replace(/\/\*[\s\S]*?\*\//g, '').trim())
    .filter((entry) => /^[A-Z][A-Z0-9_]*$/.test(entry));
}

test('backend ComplianceStatus enum matches UI reviewStatus and CompliancePanel filter options', () => {
  const values = readJavaEnum(
    'backend/src/main/java/com/aicte/smartverify/compliance/entity/ComplianceStatus.java',
  );
  assert.ok(values.length >= 5);

  const panelSource = fs.readFileSync(
    path.join(repoRoot, 'frontend/src/components/applications/CompliancePanel.jsx'),
    'utf8',
  );
  for (const value of values) {
    const mapped = reviewStatus(value, 'compliance');
    assert.notEqual(mapped.label, value.replaceAll('_', ' ').toLowerCase(),
      `ComplianceStatus.${value} should have an explicit UI label`);
    assert.ok(panelSource.includes(`value: '${value}'`),
      `CompliancePanel STATUS_OPTIONS should include ${value}`);
  }
});

test('backend VerificationStatus enum matches UI reviewStatus catalog', () => {
  const values = readJavaEnum(
    'backend/src/main/java/com/aicte/smartverify/verification/entity/VerificationStatus.java',
  );
  assert.ok(values.length >= 6);

  for (const value of values) {
    const mapped = reviewStatus(value, 'verification', value === 'VERIFIED', false);
    assert.notEqual(mapped.label, value.replaceAll('_', ' ').toLowerCase(),
      `VerificationStatus.${value} should have an explicit UI label`);
  }
});
