import test from 'node:test';
import assert from 'node:assert/strict';
import { getReturnPath } from '../src/auth/returnPath.js';

test('keeps internal deep links, search parameters and fragments', () => {
  assert.equal(getReturnPath('/documents?status=pending#list'), '/documents?status=pending#list');
});

test('rejects external destinations and authentication redirect loops', () => {
  for (const value of [undefined, null, {}, 'https://example.test', '//example.test', '/login', '/REGISTER?x=1', '/login#form', '/\\example.test']) {
    assert.equal(getReturnPath(value), '/');
  }
});
