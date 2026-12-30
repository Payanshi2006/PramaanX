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

export function analysisMessage({ pairsChecked, newFindings, skipped, aiFailures }) {
  const parts = [];
  if (pairsChecked === 0) {
    parts.push('No comparison ran. Extract readable, labeled fields from at least two documents.');
  } else {
    parts.push(pairsChecked + (pairsChecked === 1 ? ' document pair checked.' : ' document pairs checked.'));
    parts.push(newFindings + (newFindings === 1 ? ' new finding.' : ' new findings.'));
  }
  if (skipped) parts.push(skipped + (skipped === 1 ? ' document skipped.' : ' documents skipped.'));
  if (aiFailures) {
    parts.push(aiFailures + (aiFailures === 1 ? ' advisory AI check failed.' : ' advisory AI checks failed.'));
    parts.push('Local checks completed. Review the source documents before deciding.');
  }
  return parts.join(' ');
}

export function comparisonValues(row) {
  if (row.type === 'EXACT_DUPLICATE') return [];
  let evidence;
  try {
    evidence = row.evidence;
    // H2 can wrap the stored JSON string in an additional JSON string.
    if (typeof evidence === 'string') evidence = JSON.parse(evidence);
    if (typeof evidence === 'string') evidence = JSON.parse(evidence);
  } catch { return []; }
  if (!evidence?.leftVersionId || !evidence.rightVersionId) return [];
  return ['left', 'right'].map(side => {
    const doc = row.documents?.find(item => item.versionId === evidence[side + 'VersionId']);
    const masked = evidence[side];
    const value = masked === '[absent]' ? 'Not available' :
      typeof masked === 'string' && /^\*{3}.{0,2}$/u.test(masked) ? masked : 'Hidden';
    const labels = row.advisory
      ? { left: 'Reference document', right: 'Document under review' }
      : { left: 'Document A', right: 'Document B' };
    return { label: labels[side], value, doc };
  });
}
