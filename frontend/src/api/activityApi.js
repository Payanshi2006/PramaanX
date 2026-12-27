import { activityPage, notificationInbox } from './activityData.js';
import { normalizeSummary } from '../utils/dashboardData.js';
import client from './axiosClient.js';
import { recordId, unwrapResource, unwrapList } from './resourceData.js';

export function createActivityApi(api = client) {
  return {
    async audit(id, page = 0, { signal } = {}) { return activityPage(unwrapResource(await api.get(`/audit/${recordId(id)}`, { params: { page, size: 20 }, signal }))); },
    async inbox(page = 0, { signal } = {}) { return notificationInbox(unwrapResource(await api.get('/notifications', { params: { page, size: 20 }, signal }))); },
    async read(ids) { return unwrapResource(await api.post('/notifications/read', { ids })); },
    async summary({ signal } = {}) { return normalizeSummary(unwrapResource(await api.get('/dashboard/summary', { signal }))); },
    async types({ signal } = {}) { return unwrapList(await api.get('/document-types', { signal })); },
    async documents(id, { signal } = {}) { return unwrapList(await api.get(`/applications/${recordId(id)}/documents`, { signal })); },
    async upload(id, file, documentTypeCode, { signal, onUploadProgress } = {}) {
      const form = new FormData();
      form.append('file', file);
      form.append('documentTypeCode', documentTypeCode);
      return unwrapResource(await api.post(`/applications/${recordId(id)}/documents`, form, { timeout: 120000, signal, onUploadProgress }));
    },
  };
}

export default createActivityApi();
