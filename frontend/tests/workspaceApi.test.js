import test from 'node:test';
import assert from 'node:assert/strict';
import { createInstitutionApi } from '../src/api/institutionApi.js';
import { createApplicationApi } from '../src/api/applicationApi.js';
import { recordId, unwrapList, getResourceError } from '../src/api/resourceData.js';

const institution = { id: 7, name: 'Example Institute', aicteCode: '1-123', state: 'Delhi', city: 'New Delhi', email: 'contact@example.edu' };
const wrap = (data) => ({ data: { success: true, data } });

test('institution CRUD uses the shared routes, forwards cancellation and normalizes only allowed fields', async () => {
  const controller = new AbortController();
  const api = createInstitutionApi({
    get: async (url, config) => { assert.equal(config.signal, controller.signal); return wrap(url === '/institutions' ? [institution] : institution); },
    put: async (url, data) => { assert.equal(url, '/institutions/7'); assert.equal(data.email, 'contact@example.edu'); assert.equal(data.role, undefined); return wrap(institution); },
  });
  assert.equal((await api.list({ signal: controller.signal }))[0].id, 7);
  assert.equal((await api.get(7, { signal: controller.signal })).name, institution.name);
  // A separate adapter checks the exact create DTO without object-key ambiguity.
  const create = createInstitutionApi({ post: async (url, data) => {
    assert.equal(url, '/institutions');
    assert.deepEqual(data, { name: 'Example Institute', aicteCode: '1-123', state: 'Delhi', city: 'New Delhi', email: 'contact@example.edu' });
    return wrap(institution);
  } });
  await create.create({ ...institution, name: ' Example Institute ', email: 'CONTACT@example.edu', role: 'ADMIN' });
  await api.update(7, { ...institution, email: ' CONTACT@example.edu ', role: 'ADMIN' });
});

test('application creation omits client-supplied ownership/status and preserves the saved ID', async () => {
  const api = createApplicationApi({ post: async (url, data) => {
    assert.equal(url, '/applications');
    assert.deepEqual(data, { title: 'Renewal', institutionId: '7', academicYear: '2026-2027', description: '' });
    return wrap({ id: 12, ...data, status: 'DRAFT' });
  } });
  const saved = await api.create({ title: ' Renewal ', institutionId: 7, academicYear: ' 2026-2027 ', status: 'APPROVED', userId: 88 });
  assert.equal(saved.id, 12);
  assert.equal(saved.status, 'DRAFT');
});

test('invalid identifiers never reach the transport and incomplete list pages are rejected', async () => {
  const api = createApplicationApi({ get: () => { throw new Error('Must not request'); } });
  for (const value of ['../auth/me', '0', '-1', '', undefined, 1.5, Number.MAX_SAFE_INTEGER + 1]) {
    assert.throws(() => recordId(value), /Invalid record/);
    await assert.rejects(api.get(value), /Invalid record/);
  }
  assert.equal(recordId('9007199254740993'), '9007199254740993');
  assert.throws(() => unwrapList(wrap({ content: [], totalElements: 50 })), /unexpected list/);
});

test('resource validation errors stay field-specific and permission errors are not credential failures', () => {
  const result = getResourceError({ response: { status: 400, data: { message: 'Validation failed', data: { title: 'Already used', other: 'Ignore' } } } }, ['title']);
  assert.deepEqual(result, { message: 'Validation failed', fields: { title: 'Already used' } });
  assert.match(getResourceError({ response: { status: 403 } }).message, /permission/);
  assert.match(getResourceError({ request: {} }).message, /Cannot reach/);
});
