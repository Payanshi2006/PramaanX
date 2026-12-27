import test from 'node:test';
import assert from 'node:assert/strict';
import { fetchReport } from '../src/api/reportApi.js';
const response = (body, type = 'application/pdf') => ({ get: async () => ({ data: new Blob([body]), headers: { 'content-type': type } }) });
test('PDF download rejects empty, mislabeled, and non-PDF payloads', async () => {
 for (const api of [response(''), response('<html>Error</html>'), response('%PDF-1.7', 'application/json')]) await assert.rejects(fetchReport(7, {}, api));
 assert.equal(await (await fetchReport(7, {}, response('%PDF-1.7\nzero findings'))).slice(0, 5).text(), '%PDF-');
});
