import test from 'node:test';
import assert from 'node:assert/strict';
import { filterApplications, listOptions, pageApplications } from '../src/utils/applicationFilters.js';
import { displayDate } from '../src/utils/display.js';
import { applicationStatuses } from '../src/config/applicationStatuses.js';

const applications = [
  { id: 1, title: 'Renewal', institutionName: 'North Institute', academicYear: '2026-2027', status: 'DRAFT' },
  { id: 2, title: 'New programme', institutionName: 'South Institute', academicYear: '2025-2026', status: 'APPROVED' },
];

test('search is case-insensitive and combines institution/title/year/id with status', () => {
  assert.equal(filterApplications(applications, { query: ' north ', status: 'DRAFT' }).length, 1);
  assert.equal(filterApplications(applications, { query: 'north', status: 'APPROVED' }).length, 0);
  assert.equal(filterApplications(applications, { query: '2025-2026' })[0].id, 2);
  assert.equal(filterApplications(applications, { query: '2' }).length, 2);
  assert.deepEqual(filterApplications(applications, { query: 'no match' }), []);
});

test('URL filters reject unknown/prototype status values and invalid page numbers', () => {
  assert.deepEqual(listOptions(new URLSearchParams('q=renewal&status=DRAFT&page=2')), { query: 'renewal', status: 'DRAFT', page: 2 });
  for (const value of ['-2', '0', 'NaN', '1.5', '999999999999999999999999']) assert.equal(listOptions(new URLSearchParams(`page=${value}`)).page, 1);
  for (const value of ['toString', '__proto__', 'UNKNOWN']) assert.equal(listOptions(new URLSearchParams(`status=${value}`)).status, '');
});

test('pagination clamps missing pages and handles empty collections', () => {
  assert.deepEqual(pageApplications(applications, 99, 1), { items: [applications[1]], current: 2, pages: 2 });
  assert.deepEqual(pageApplications([], 2), { items: [], current: 1, pages: 1 });
  assert.equal(Object.keys(applicationStatuses).length, 5);
});

test('absent and invalid dates stay readable without inventing timestamps', () => {
  for (const value of [null, undefined, '', 'invalid']) assert.equal(displayDate(value), 'Not available');
  assert.notEqual(displayDate('2026-12-21T00:00:00Z'), 'Not available');
});
