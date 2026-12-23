import axiosClient from './axiosClient.js';
import { recordId, unwrapResource, unwrapList } from './resourceData.js';

function application(data) {
  recordId(data?.id);
  if (typeof data.title !== 'string' || !data.title.trim()) throw new Error('Invalid application response.');
  return data;
}

export function createApplicationApi(client = axiosClient) {
  return {
    async create(values) {
      const payload = {
        title: values.title.trim(), institutionId: recordId(values.institutionId),
        academicYear: values.academicYear.trim(), description: values.description?.trim() || '',
      };
      return application(unwrapResource(await client.post('/applications', payload)));
    },
    async list({ signal } = {}) { return unwrapList(await client.get('/applications', { signal })).map(application); },
    async get(id, { signal } = {}) { return application(unwrapResource(await client.get(`/applications/${recordId(id)}`, { signal }))); },
  };
}

export default createApplicationApi();
