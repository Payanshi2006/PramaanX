export function validateLogin({ email = '', password = '' }) {
  const errors = {};
  if (!email.trim()) errors.email = 'Email address is required.';
  else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) errors.email = 'Enter a valid email address.';
  if (!password.trim()) errors.password = 'Password is required.';
  return errors;
}

export function validateRegistration(values) {
  const errors = validateLogin(values);
  if (!values.fullName?.trim()) errors.fullName = 'Full name is required.';
  else if (values.fullName.trim().length > 120) errors.fullName = 'Full name must not exceed 120 characters.';
  if (values.email?.trim().length > 180) errors.email = 'Email must not exceed 180 characters.';
  if (!errors.password && (values.password.length < 8 || values.password.length > 100)) {
    errors.password = 'Password must be between 8 and 100 characters.';
  }
  if (values.confirmPassword !== values.password) errors.confirmPassword = 'Passwords must match.';
  if (values.role !== 'INSTITUTION') errors.role = 'Only institution accounts can self-register.';
  return errors;
}

export function getFormError(error, allowedFields = []) {
  if (!error.response) {
    return { message: error.request
      ? 'Cannot reach the server. Check your connection and try again.'
      : error.message || 'Something went wrong. Please try again.', fields: {} };
  }
  const status = error.response.status;
  const envelope = error.response.data;
  const fields = {};
  if (status === 400 && envelope?.data && typeof envelope.data === 'object') {
    for (const field of allowedFields) {
      if (typeof envelope.data[field] === 'string') fields[field] = envelope.data[field];
    }
  }
  let message = 'Something went wrong. Please try again.';
  if (status === 401) message = 'Incorrect email or password. Please try again.';
  else if (status >= 500) message = 'The server is unavailable. Please try again shortly.';
  else if (typeof envelope?.message === 'string') message = envelope.message;
  return { message, fields };
}
