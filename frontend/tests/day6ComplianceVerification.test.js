import test from 'node:test';
import assert from 'node:assert/strict';
import { createReviewApi } from '../src/api/reviewApi.js';
import { isExpiryWarning, isQrWarning } from '../src/utils/reviewStatus.js';

const wrap = (data) => ({ data: { success: true, data } });

test('compliance status filter appends encoded query only when provided', async () => {
  const seen = [];
  const api = createReviewApi({
    get: async (url) => {
      seen.push(url);
      return wrap({ items: [] });
    },
  });
  await api.compliance(7);
  await api.compliance(7, { status: 'MANUAL_REVIEW_REQUIRED' });
  assert.deepEqual(seen, ['/compliance/7', '/compliance/7?status=MANUAL_REVIEW_REQUIRED']);
});

test('overrideCompliance posts status and justification comment to result endpoint', async () => {
  const api = createReviewApi({
    post: async (url, body) => {
      assert.equal(url, '/compliance/7/results/12/override');
      assert.deepEqual(body, { status: 'COMPLIANT', comment: 'Confirmed manually with issuer' });
      return wrap({ id: 12, status: 'COMPLIANT', overridden: true });
    },
  });
  const res = await api.overrideCompliance(7, 12, {
    status: 'COMPLIANT',
    comment: 'Confirmed manually with issuer',
  });
  assert.equal(res.overridden, true);
});

test('verification source registry API methods call expected endpoints', async () => {
  const seen = [];
  const api = createReviewApi({
    get: async (url) => { seen.push(['GET', url]); return wrap([]); },
    post: async (url, body) => { seen.push(['POST', url, body]); return wrap({ id: 1 }); },
    put: async (url, body) => { seen.push(['PUT', url, body]); return wrap({ id: 1 }); },
    delete: async (url) => { seen.push(['DELETE', url]); return wrap({ id: 1, active: false }); },
  });
  await api.sources();
  await api.sources({ active: true });
  await api.createSource({ name: 'AICTE', sourceType: 'QR', allowedDomain: 'verify.aicte.gov.in' });
  await api.updateSource(1, { name: 'AICTE', sourceType: 'QR', allowedDomain: 'verify.aicte.gov.in', active: true });
  await api.deactivateSource(1);
  assert.deepEqual(seen.map(([method, url]) => `${method} ${url}`), [
    'GET /verification/sources',
    'GET /verification/sources?active=true',
    'POST /verification/sources',
    'PUT /verification/sources/1',
    'DELETE /verification/sources/1',
  ]);
});

test('QR and expiry warning helpers detect warning messages accurately', () => {
  assert.equal(isQrWarning('Invalid QR content warning: unsafe URI scheme blocked'), true);
  assert.equal(isQrWarning('QR URL blocked (not opened): Host is not allowed'), true);
  assert.equal(isQrWarning('QR URL matched active source'), false);
  assert.equal(isExpiryWarning('WARNING: NOC expires soon on 2027-01-10 (14 days remaining)'), true);
  assert.equal(isExpiryWarning('No expired documents found'), false);
});
