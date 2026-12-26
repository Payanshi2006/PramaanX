const names = {
  institution_name: 'Institution name', registration_id: 'Registration ID', certificate_id: 'Certificate ID',
  issue_date: 'Issue date', valid_until: 'Expiry date', address: 'Address',
};

export function explainFinding({ field, type }) {
  const label = names[field] || 'Document field';
  if (type === 'EXACT_DUPLICATE') return 'The same file was uploaded in another application for this institution.';
  if (type === 'MISSING') return label + ' is missing from one or both documents.';
  if (type === 'UNREADABLE') return label + ' could not be interpreted reliably. Check the original document.';
  if (type !== 'MISMATCH') return label + ' needs review.';
  if (field === 'address') return 'Address details differ. Check building numbers, postal codes and street names.';
  if (field?.endsWith('_id')) return label + ' differs. Letter case and leading zeros count.';
  if (field === 'institution_name') return 'Institution names differ even after ignoring case and extra spaces.';
  return label + ' differs between the two documents.';
}
