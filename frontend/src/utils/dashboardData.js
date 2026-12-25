function count(value) {
  if (!Number.isSafeInteger(value) || value < 0) throw new Error('Invalid dashboard count.');
  return value;
}

function counts(value) {
  if (!value || typeof value !== 'object' || Array.isArray(value)) throw new Error('Invalid status counts.');
  return Object.fromEntries(Object.entries(value).map(([key, value]) => [key, count(value)]));
}

export function normalizeSummary(data) {
  const applications = count(data.applications);
  const documents = count(data.documents);
  const unreadNotifications = count(data.unreadNotifications);
  const applicationStatusCounts = counts(data.applicationStatusCounts);
  const documentStatusCounts = counts(data.documentStatusCounts);
  if (Object.values(applicationStatusCounts).reduce((sum, value) => sum + value, 0) !== applications
      || Object.values(documentStatusCounts).reduce((sum, value) => sum + value, 0) !== documents) {
    throw new Error('Dashboard totals do not match status counts.');
  }
  return { applications, documents, unreadNotifications, applicationStatusCounts, documentStatusCounts };
}
