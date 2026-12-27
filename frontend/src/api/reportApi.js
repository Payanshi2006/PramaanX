import client from './axiosClient.js';
import { recordId } from './resourceData.js';
export async function fetchReport(id, { signal } = {}, api = client) {
  const response = await api.get(`/reports/${recordId(id)}`, { responseType: 'blob', timeout: 120000, signal, headers: { Accept: 'application/pdf' } });
  if (!response.headers['content-type']?.toLowerCase().startsWith('application/pdf') || !response.data?.size) throw new Error('Server did not return a PDF report.');
  if (await response.data.slice(0, 5).text() !== '%PDF-') throw new Error('Server returned an invalid PDF file.');
  return response.data;
}
