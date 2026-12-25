export const applicationSections = [
  { id: 'overview', label: 'Overview' },
  { id: 'documents', label: 'Documents' },
  { id: 'extraction', label: 'Extraction review' },
  { id: 'anomalies', label: 'Anomalies' },
  { id: 'compliance', label: 'Compliance' },
  { id: 'verification', label: 'Verification history' },
  { id: 'audit', label: 'Audit timeline' },
];

export function sectionFromParams(params) {
  const value = params.get('tab');
  return applicationSections.some((section) => section.id === value) ? value : 'overview';
}

export function selectedDocument(records, selectedId) {
  return records.find((record) => String(record.id) === String(selectedId)) || records[0] || null;
}
