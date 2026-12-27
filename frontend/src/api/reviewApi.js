import client from './axiosClient.js';
import { recordId, unwrapList, unwrapResource } from './resourceData.js';

export function createReviewApi(api = client) {
  return {
    async extractions(applicationId, { signal } = {}) { return unwrapList(await api.get(`/applications/${recordId(applicationId)}/extractions`, { signal })); },
    async extract(documentId, { signal } = {}) { return unwrapResource(await api.post(`/documents/${recordId(documentId)}/extract`, undefined, { signal, timeout: 120000 })); },
    async reExtract(documentId, { signal } = {}) { return unwrapResource(await api.post(`/documents/${recordId(documentId)}/re-extract`, undefined, { signal, timeout: 120000 })); },
    async updateExtractedData(documentId, payload, { signal } = {}) { return unwrapResource(await api.put(`/documents/${recordId(documentId)}/extracted-data`, payload, { signal })); },
    async download(documentId, { signal } = {}) { return (await api.get(`/documents/${recordId(documentId)}/download`, { responseType: 'blob', signal })).data; },
    async compliance(applicationId, { signal, status } = {}) {
      const query = status ? `?status=${encodeURIComponent(status)}` : '';
      const report = unwrapResource(await api.get(`/compliance/${recordId(applicationId)}${query}`, { signal }));
      if (!Array.isArray(report.items)) throw new Error('The server returned an unexpected list. Please try again.');
      return report.items;
    },
    async overrideCompliance(applicationId, resultId, payload, { signal } = {}) {
      return unwrapResource(await api.post(
        `/compliance/${recordId(applicationId)}/results/${recordId(resultId)}/override`,
        payload,
        { signal },
      ));
    },
    async summary(applicationId, { signal } = {}) { return unwrapResource(await api.get(`/compliance/${recordId(applicationId)}/summary`, { signal })); },
    async runCompliance(applicationId) { return unwrapResource(await api.post(`/compliance/${recordId(applicationId)}/run`, undefined, { timeout: 120000 })); },
    async verifyStored(document, { signal } = {}) { return unwrapResource(await api.post(`/verification/${recordId(document.id)}/stored`, undefined, { signal, timeout: 120000 })); },
    async reviewQueue({ signal } = {}) { return unwrapList(await api.get('/verification/manual-review-queue', { signal })); },
    async history(documentId, { signal } = {}) { return unwrapList(await api.get(`/verification/${recordId(documentId)}/history`, { signal })); },
    async sources({ signal, active } = {}) {
      const query = typeof active === 'boolean' ? `?active=${active}` : '';
      return unwrapList(await api.get(`/verification/sources${query}`, { signal }));
    },
    async createSource(payload, { signal } = {}) {
      return unwrapResource(await api.post('/verification/sources', payload, { signal }));
    },
    async updateSource(id, payload, { signal } = {}) {
      return unwrapResource(await api.put(`/verification/sources/${recordId(id)}`, payload, { signal }));
    },
    async deactivateSource(id, { signal } = {}) {
      return unwrapResource(await api.delete(`/verification/sources/${recordId(id)}`, { signal }));
    },
  };
}

export default createReviewApi();
