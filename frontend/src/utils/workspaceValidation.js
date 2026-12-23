function requiredText(errors, values, key, label, limit) {
  if (!values[key]?.trim()) errors[key] = `${label} is required.`;
  else if (values[key].trim().length > limit) errors[key] = `${label} must not exceed ${limit} characters.`;
}

export function validateInstitution(values) {
  const errors = {};
  for (const [key, label, limit] of [['name', 'Institution name', 180], ['aicteCode', 'AICTE code', 50], ['state', 'State / Union territory', 80], ['city', 'City', 80], ['email', 'Institution email', 180]]) {
    requiredText(errors, values, key, label, limit);
  }
  if (!errors.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(values.email.trim())) errors.email = 'Enter a valid email address.';
  return errors;
}

export function validateApplication(values, institutions) {
  const errors = {};
  requiredText(errors, values, 'title', 'Application title', 160);
  if (!institutions.some((item) => String(item.id) === String(values.institutionId))) errors.institutionId = 'Choose an available institution.';
  const year = /^(\d{4})-(\d{4})$/.exec(values.academicYear?.trim() || '');
  if (!year || Number(year[2]) !== Number(year[1]) + 1) errors.academicYear = 'Enter consecutive academic years, for example 2026-2027.';
  if (values.description?.trim().length > 1000) errors.description = 'Description must not exceed 1000 characters.';
  return errors;
}
