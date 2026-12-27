import test from 'node:test';
import assert from 'node:assert/strict';
import { createActivityApi } from '../src/api/activityApi.js';
import { validateUpload, MAX_UPLOAD_BYTES } from '../src/utils/uploadValidation.js';

const wrap = (data) => ({ data: { success: true, data } });
const types = [{ code: 'NOC', name: 'NOC', allowedMimeTypes: 'application/pdf,image/png', maxSizeBytes: MAX_UPLOAD_BYTES }];

test('upload validation requires type, supported non-empty file and configured size limits', () => {
  const file = { name: 'test.pdf', type: 'application/pdf', size: 123 };
  assert.deepEqual(validateUpload(file, 'NOC', types), {});
  assert.ok(validateUpload(null, 'NOC', types).file);
  assert.ok(validateUpload(file, 'UNKNOWN', types).documentTypeCode);
  assert.ok(validateUpload({ ...file, name: 'test.exe' }, 'NOC', types).file);
  assert.ok(validateUpload({ ...file, type: 'image/png' }, 'NOC', types).file);
  assert.ok(validateUpload({ ...file, size: 0 }, 'NOC', types).file);
  assert.ok(validateUpload({ ...file, size: MAX_UPLOAD_BYTES + 1 }, 'NOC', types).file);
  assert.ok(validateUpload({ ...file, size: 500 }, 'NOC', [{ ...types[0], maxSizeBytes: 100 }]).file);
});

test('multipart upload never sends a user or institution identity or overrides the boundary', async () => {
  const file = new File(['document'], 'noc.pdf', { type: 'application/pdf' });
  const api = createActivityApi({ post: async (url, body, config) => {
    assert.equal(url, '/applications/7/documents');
    assert.ok(body instanceof FormData);
    assert.deepEqual([...body.keys()], ['file', 'documentTypeCode']);
    assert.equal(body.get('documentTypeCode'), 'NOC');
    assert.equal(config.headers, undefined);
    assert.equal(config.timeout, 120000);
    return wrap({ id: 1 });
  } });
  assert.equal((await api.upload(7, file, 'NOC')).id, 1);
});

test('audit and notifications request bounded pages with cancellation and mark-read uses only IDs', async () => {
  const controller = new AbortController();
  const api = createActivityApi({
    get: async (url, config) => {
      assert.ok(['/audit/7', '/notifications'].includes(url));
      assert.deepEqual(config.params, { page: 2, size: 20 });
      assert.equal(config.signal, controller.signal);
      const page = { content: [], page: 2, size: 20, totalElements: 0, hasNext: false };
      return wrap(url === '/notifications' ? { notifications: page, unreadCount: 0 } : page);
    },
    post: async (url, data) => { assert.equal(url, '/notifications/read'); assert.deepEqual(data, { ids: [4] }); return wrap({ unreadCount: 0 }); },
  });
  await api.audit(7, 2, { signal: controller.signal });
  await api.inbox(2, { signal: controller.signal });
  assert.equal((await api.read([4])).unreadCount, 0);
});
