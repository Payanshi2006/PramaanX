import test from 'node:test';
import assert from 'node:assert/strict';
import { activityPage, notificationInbox } from '../src/api/activityData.js';
test('empty activity is a valid page; missing/null content is a retryable error', () => {
 const empty = { content: [], page: 0, size: 20, totalElements: 0, hasNext: false };
 assert.equal(activityPage(empty), empty);
 for (const invalid of [null, {}, { ...empty, content: null }, { ...empty, page: -1 }, { ...empty, hasNext: 'false' }]) assert.throws(() => activityPage(invalid));
 assert.equal(notificationInbox({ notifications: empty, unreadCount: 0 }).unreadCount, 0);
 assert.throws(() => notificationInbox({ notifications: empty, unreadCount: -1 }));
});
