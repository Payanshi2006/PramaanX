import test from 'node:test';
import assert from 'node:assert/strict';
import { createAuthApi } from '../src/api/authApi.js';

test('login normalizes email, preserves password and uses the public endpoint', async () => {
  const api = createAuthApi({ post: async (url, body, config) => {
    assert.equal(url, '/auth/login');
    assert.deepEqual(body, { email: 'user@example.edu', password: ' secret  ' });
    assert.equal(config.skipAuth, true);
    return { data: { success: true, data: { token: 'issued-token', user: { id: 1 } } } };
  } });
  assert.equal((await api.login({ email: ' User@Example.edu ', password: ' secret  ' })).token, 'issued-token');
});

test('registration expects a user response, not a login token', async () => {
  const api = createAuthApi({ post: async (url, body, config) => {
    assert.equal(url, '/auth/register');
    assert.deepEqual(body, { fullName: 'Student User', email: 'student@example.edu', password: 'password1', role: 'INSTITUTION' });
    assert.equal(config.skipAuth, true);
    return { data: { success: true, data: { id: 2, role: 'INSTITUTION' } } };
  } });
  assert.equal((await api.register({ fullName: ' Student User ', email: 'STUDENT@example.edu', password: 'password1' })).id, 2);
});

test('current-user lookup passes cancellation signal and preserves HTTP errors', async () => {
  const controller = new AbortController();
  const error = new Error('Unauthorized');
  const api = createAuthApi({ get: async (url, config) => {
    assert.equal(url, '/auth/me');
    assert.equal(config.signal, controller.signal);
    throw error;
  } });
  await assert.rejects(api.getCurrentUser({ signal: controller.signal }), (actual) => actual === error);
});

test('rejects malformed or unsuccessful success envelopes', async () => {
  for (const data of [null, {}, { success: false, data: {} }, { success: true, data: null }]) {
    const api = createAuthApi({ get: async () => ({ data }) });
    await assert.rejects(api.getCurrentUser(), /unexpected authentication response/);
  }
});
