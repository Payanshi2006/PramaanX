import test from 'node:test';
import assert from 'node:assert/strict';
import { AxiosError } from 'axios';
import { createApiClient } from '../src/api/axiosClient.js';

test('uses configured base URL, timeout and no credentials for a public request', async () => {
  const client = createApiClient({ baseURL: 'https://example.test/api' });
  client.defaults.adapter = async (config) => {
    assert.equal(config.baseURL, 'https://example.test/api');
    assert.equal(config.timeout, 15000);
    assert.equal(config.headers.get('Authorization'), undefined);
    return { data: { success: true, data: { id: 1 } }, status: 200, config };
  };
  assert.deepEqual((await client.get('/institutions')).data, { success: true, data: { id: 1 } });
});

test('reads the current token per request, including after logout', async () => {
  let token = 'server-token';
  const client = createApiClient({ getToken: () => token });
  const headers = [];
  client.defaults.adapter = async (config) => {
    headers.push(config.headers.get('Authorization'));
    return { data: {}, status: 200, config };
  };
  await client.get('/auth/me');
  token = null;
  await client.get('/auth/me');
  assert.deepEqual(headers, ['Bearer server-token', undefined]);
});

test('retains backend error status and field validation details', async () => {
  const client = createApiClient();
  const data = { success: false, message: 'Validation failed', data: { email: 'Invalid email' } };
  client.defaults.adapter = async (config) => {
    throw new AxiosError('Request failed', 'ERR_BAD_REQUEST', config, null, { status: 400, data });
  };
  await assert.rejects(client.post('/auth/register', {}), (error) => {
    assert.equal(error.response.status, 400);
    assert.deepEqual(error.response.data, data);
    return true;
  });
});


test('public login never sends an existing token or triggers global logout', async () => {
  let signedOut = false;
  const client = createApiClient({ getToken: () => 'old-token', onUnauthorized: () => { signedOut = true; } });
  client.defaults.adapter = async (config) => {
    assert.equal(config.headers.get('Authorization'), undefined);
    throw new AxiosError('Unauthorized', 'ERR_BAD_REQUEST', config, null, { status: 401 });
  };
  await assert.rejects(client.post('/auth/login', {}, { skipAuth: true }));
  assert.equal(signedOut, false);
});

test('protected 401 invalidates only the matching session, while 403 does not', async () => {
  let count = 0;
  let token = 'first-token';
  const client = createApiClient({ getToken: () => token, onUnauthorized: () => { count += 1; } });
  client.defaults.adapter = async (config) => {
    const status = config.url === '/forbidden' ? 403 : 401;
    if (config.url === '/stale') token = 'new-token';
    throw new AxiosError('Rejected', 'ERR_BAD_REQUEST', config, null, { status });
  };
  await assert.rejects(client.get('/auth/me'));
  assert.equal(count, 1);
  await assert.rejects(client.get('/forbidden'));
  await assert.rejects(client.get('/stale'));
  assert.equal(count, 1);
});
