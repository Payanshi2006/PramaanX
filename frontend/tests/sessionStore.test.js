import test from 'node:test';
import assert from 'node:assert/strict';
import { createSession, createSessionStore, SESSION_KEY } from '../src/auth/sessionStore.js';

function storage() {
  const values = new Map();
  return { getItem: (key) => values.get(key), setItem: (key, value) => values.set(key, value), removeItem: (key) => values.delete(key) };
}

test('accepts a server-issued session and rejects malformed expiry or token type', () => {
  assert.deepEqual(createSession({ token: ' token ', tokenType: 'Bearer', expiresInMs: 5000 }, 1000), { token: 'token', expiresAt: 6000 });
  for (const change of [{ token: '' }, { tokenType: 'Basic' }, { expiresInMs: -1 }, { expiresInMs: '5000' }, { expiresInMs: Infinity }]) {
    assert.throws(() => createSession({ token: 'token', tokenType: 'Bearer', expiresInMs: 5000, ...change }), /invalid login session/);
  }
});

test('persists only token and deadline, restores across store instances, and clears logout', () => {
  const saved = storage();
  const first = createSessionStore(saved);
  const session = { token: 'token', expiresAt: Date.now() + 60000 };
  first.save({ ...session, user: { role: 'ADMIN' }, password: 'never-store' });
  assert.deepEqual(JSON.parse(saved.getItem(SESSION_KEY)), session);
  const second = createSessionStore(saved);
  assert.deepEqual(second.read(), session);
  second.clear();
  assert.equal(second.read(), null);
  assert.equal(saved.getItem(SESSION_KEY), undefined);
});

test('discards corrupt, expired or incomplete stored sessions', () => {
  for (const value of ['not json', '{}', JSON.stringify({ token: 'old', expiresAt: Date.now() - 1 })]) {
    const saved = storage();
    saved.setItem(SESSION_KEY, value);
    const store = createSessionStore(saved);
    assert.equal(store.read(), null);
    assert.equal(saved.getItem(SESSION_KEY), undefined);
  }
});

test('keeps authentication usable in memory when browser storage is blocked', () => {
  const blocked = new Proxy({}, { get: () => () => { throw new Error('Blocked'); } });
  const store = createSessionStore(blocked);
  const session = { token: 'token', expiresAt: Date.now() + 60000 };
  store.save(session);
  assert.deepEqual(store.read(), session);
  store.clear();
  assert.equal(store.read(), null);
});
