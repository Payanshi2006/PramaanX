import test from 'node:test';
import assert from 'node:assert/strict';
import { getResourceError } from '../src/api/resourceData.js';
import { focusFirstError } from '../src/utils/formFocus.js';
test('server inline validation accepts known fields only and directs focus', () => {
 const failure = getResourceError({ response: { status: 422, data: { message: 'Check the form', data: { title: 'Already used', role: 'ignored' } } } }, ['title']);
 assert.deepEqual(failure.fields, { title: 'Already used' });
 let focused = ''; focusFirstError({ elements: { namedItem: name => ({ focus: () => { focused = name; } }) } }, failure.fields);
 assert.equal(focused, 'title'); focusFirstError(null, {});
 assert.match(getResourceError({ response: { status: 429 } }).message, /wait a moment/);
});
