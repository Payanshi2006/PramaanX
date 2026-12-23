import test from 'node:test';
import assert from 'node:assert/strict';
import { validateLogin, validateRegistration, getFormError } from '../src/auth/formValidation.js';

const valid = { fullName: 'Test User', email: 'user@example.edu', password: 'password1', confirmPassword: 'password1', role: 'INSTITUTION' };

test('login rejects blanks and invalid email but accepts existing short passwords', () => {
  assert.deepEqual(Object.keys(validateLogin({ email: ' ', password: ' ' })), ['email', 'password']);
  assert.ok(validateLogin({ email: 'bad-email', password: 'password1' }).email);
  assert.deepEqual(validateLogin({ email: ' User@Example.edu ', password: 'short' }), {});
});

test('registration validates DTO limits, confirmation and self-registration role', () => {
  assert.deepEqual(validateRegistration(valid), {});
  for (const [field, value] of [['fullName', ' '], ['fullName', 'x'.repeat(121)], ['email', 'a'.repeat(180) + '@x.edu'], ['password', 'short'], ['password', 'x'.repeat(101)], ['confirmPassword', 'different'], ['role', 'ADMIN']]) {
    assert.ok(validateRegistration({ ...valid, [field]: value })[field], field);
  }
});

test('maps known validation fields, wrong credentials and server/network failures', () => {
  const details = getFormError({ response: { status: 400, data: { message: 'Validation failed', data: { email: 'Email taken', hidden: 'Ignore', password: {} } } } }, ['email', 'password']);
  assert.deepEqual(details, { message: 'Validation failed', fields: { email: 'Email taken' } });
  assert.match(getFormError({ response: { status: 401 } }).message, /Incorrect email or password/);
  assert.match(getFormError({ response: { status: 500 } }).message, /server is unavailable/);
  assert.match(getFormError({ request: {} }).message, /Cannot reach the server/);
});
