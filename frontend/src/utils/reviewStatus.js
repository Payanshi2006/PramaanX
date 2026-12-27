const compliance = {
  PENDING: ['Pending', 'secondary'], COMPLIANT: ['Compliant', 'success'], NON_COMPLIANT: ['Non-compliant', 'danger'],
  MANUAL_REVIEW_REQUIRED: ['Manual review required', 'warning'], NOT_APPLICABLE: ['Not applicable', 'secondary'],
};
const verification = {
  VERIFIED: ['Verified', 'success'], MISMATCH_DETECTED: ['Mismatch detected', 'danger'], EXPIRED: ['Expired', 'danger'],
  VERIFICATION_PENDING: ['Verification pending', 'secondary'], SOURCE_UNAVAILABLE: ['Source unavailable', 'warning'],
  MANUAL_REVIEW_REQUIRED: ['Manual review required', 'warning'],
};

export function reviewStatus(value, domain = 'compliance', verified = false, needsHumanReview = false) {
  const catalog = domain === 'verification' ? verification : compliance;
  if (domain === 'verification' && value === 'VERIFIED' && (!verified || needsHumanReview)) return { label: 'Manual review required', tone: 'warning' };
  const known = Object.hasOwn(catalog, value) ? catalog[value] : null;
  return { label: known?.[0] || (typeof value === 'string' && value ? value.replaceAll('_', ' ').toLowerCase() : 'Unknown'), tone: known?.[1] || 'secondary' };
}

export function isQrWarning(summary) {
  if (typeof summary !== 'string') return false;
  return /^(invalid qr content warning:|qr url blocked)/i.test(summary.trim());
}

export function isExpiryWarning(reason) {
  if (typeof reason !== 'string') return false;
  return /^warning:.*expir/i.test(reason.trim());
}

export function normalizeCompliance(items) {
  return items.map((item) => {
    const ruleCode = item?.ruleCode || item?.rule?.ruleCode;
    if (!item || typeof ruleCode !== 'string' || !ruleCode.trim() || typeof item.status !== 'string') throw new Error('Unexpected compliance result.');
    if ((item.description != null && typeof item.description !== 'string')
        || (item.rule?.description != null && typeof item.rule.description !== 'string')
        || (item.reason != null && typeof item.reason !== 'string')) throw new Error('Unexpected compliance text.');
    return { ...item, ruleCode, description: item.description || item.rule?.description || '' };
  });
}
