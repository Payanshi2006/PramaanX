import test from 'node:test';
import assert from 'node:assert/strict';
import { normalizeSummary } from '../src/utils/dashboardData.js';
test('dashboard preserves status totals from the server without inventing counts', () => {
 const data = { applications: 5, documents: 3, unreadNotifications: 2, applicationStatusCounts: { DRAFT: 2, UNDER_REVIEW: 1, APPROVED: 1, REJECTED: 1 }, documentStatusCounts: { UPLOADED: 1, EXTRACTED: 2 } };
 assert.deepEqual(normalizeSummary(data), data);
 assert.throws(() => normalizeSummary({ ...data, applications: 6 }));
 assert.throws(() => normalizeSummary({ ...data, documentStatusCounts: { UPLOADED: 4 } }));
 for (const value of [-1, 1.5, '5', NaN, Infinity]) assert.throws(() => normalizeSummary({ ...data, applications: value }));
});
