import test from 'node:test';
import assert from 'node:assert/strict';
import { requireUser, USER_ROLES } from '../src/auth/user.js';

test('accepts all server roles and discards unrelated user fields', () => {
  for (const role of USER_ROLES) {
    const user = { id: 1, fullName: 'Test User', email: 'user@example.edu', role };
    assert.deepEqual(requireUser({ ...user, password: 'never-copy' }), user);
  }
});

test('rejects unsupported roles and incomplete user responses', () => {
  for (const user of [null, {}, { id: 1, fullName: 'User', email: 'user@example.edu', role: 'UNKNOWN' }]) {
    assert.throws(() => requireUser(user), /invalid user profile/);
  }
});
