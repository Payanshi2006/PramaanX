import { applicationStatuses } from '../config/applicationStatuses.js';

export function filterApplications(applications, { query = '', status = '' } = {}) {
  const needle = query.trim().toLocaleLowerCase();
  return applications.filter((item) => (!status || item.status === status)
    && (!needle || [item.id, item.title, item.institutionName, item.institutionId, item.academicYear]
      .some((value) => value != null && String(value).toLocaleLowerCase().includes(needle))));
}

export function listOptions(params) {
  const rawStatus = params.get('status') || '';
  const rawPage = params.get('page') || '1';
  return {
    query: params.get('q') || '', status: Object.hasOwn(applicationStatuses, rawStatus) ? rawStatus : '',
    page: /^[1-9]\d*$/.test(rawPage) && Number.isSafeInteger(Number(rawPage)) ? Number(rawPage) : 1,
  };
}

export function pageApplications(applications, page = 1, pageSize = 10) {
  const pages = Math.max(1, Math.ceil(applications.length / pageSize));
  const current = Math.min(Math.max(1, page), pages);
  return { items: applications.slice((current - 1) * pageSize, current * pageSize), current, pages };
}
