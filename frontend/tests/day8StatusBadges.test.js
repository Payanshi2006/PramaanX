import test from 'node:test';
import assert from 'node:assert/strict';
import { isExpiryWarning, isQrWarning, reviewStatus } from '../src/utils/reviewStatus.js';

test('all compliance status enum values map to expected badge labels and tones', () => {
  assert.deepEqual(reviewStatus('PENDING', 'compliance'), { label: 'Pending', tone: 'secondary' });
  assert.deepEqual(reviewStatus('COMPLIANT', 'compliance'), { label: 'Compliant', tone: 'success' });
  assert.deepEqual(reviewStatus('NON_COMPLIANT', 'compliance'), { label: 'Non-compliant', tone: 'danger' });
  assert.deepEqual(reviewStatus('MANUAL_REVIEW_REQUIRED', 'compliance'), { label: 'Manual review required', tone: 'warning' });
  assert.deepEqual(reviewStatus('NOT_APPLICABLE', 'compliance'), { label: 'Not applicable', tone: 'secondary' });
});

test('all verification status enum values map safely without false Verified badges', () => {
  assert.deepEqual(reviewStatus('VERIFIED', 'verification', true, false), { label: 'Verified', tone: 'success' });
  assert.deepEqual(reviewStatus('VERIFIED', 'verification', false, false), { label: 'Manual review required', tone: 'warning' });
  assert.deepEqual(reviewStatus('VERIFIED', 'verification', true, true), { label: 'Manual review required', tone: 'warning' });
  assert.deepEqual(reviewStatus('MISMATCH_DETECTED', 'verification'), { label: 'Mismatch detected', tone: 'danger' });
  assert.deepEqual(reviewStatus('EXPIRED', 'verification'), { label: 'Expired', tone: 'danger' });
  assert.deepEqual(reviewStatus('VERIFICATION_PENDING', 'verification'), { label: 'Verification pending', tone: 'secondary' });
  assert.deepEqual(reviewStatus('SOURCE_UNAVAILABLE', 'verification'), { label: 'Source unavailable', tone: 'warning' });
  assert.deepEqual(reviewStatus('MANUAL_REVIEW_REQUIRED', 'verification'), { label: 'Manual review required', tone: 'warning' });
});

test('unknown status falls back cleanly and warning badges detect QR/expiry notices', () => {
  assert.deepEqual(reviewStatus('', 'compliance'), { label: 'Unknown', tone: 'secondary' });
  assert.deepEqual(reviewStatus('CUSTOM_HOLD', 'compliance'), { label: 'custom hold', tone: 'secondary' });
  assert.equal(isQrWarning('QR URL blocked (not opened): untrusted host'), true);
  assert.equal(isQrWarning('Invalid QR content warning: blank'), true);
  assert.equal(isExpiryWarning('WARNING: FIRE_NOC expires soon on 2027-01-15 (16 days remaining)'), true);
  assert.equal(isExpiryWarning('WARNING: FIRE_NOC expires today (2026-12-30)'), true);
});
