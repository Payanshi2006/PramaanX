import axiosClient from './axiosClient.js';
import { recordId, unwrapResource, unwrapList } from './resourceData.js';

function institution(data) {
  recordId(data?.id);
  if (typeof data.name !== 'string' || !data.name.trim()) throw new Error('Invalid institution response.');
  return data;
}

function payload(values) {
  return Object.fromEntries(['name', 'aicteCode', 'state', 'city', 'email'].map((key) => [key,
    key === 'email' ? values[key].trim().toLowerCase() : values[key].trim(),
  ]));
}

export function createInstitutionApi(client = axiosClient) {
  return {
    async list({ signal } = {}) { return unwrapList(await client.get('/institutions', { signal })).map(institution); },
    async get(id, { signal } = {}) { return institution(unwrapResource(await client.get(`/institutions/${recordId(id)}`, { signal }))); },
    async create(values) { return institution(unwrapResource(await client.post('/institutions', payload(values)))); },
    async update(id, values) { return institution(unwrapResource(await client.put(`/institutions/${recordId(id)}`, payload(values)))); },
  };
}

export default createInstitutionApi();
