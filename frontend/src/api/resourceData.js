export function recordId(value) {
  if ((typeof value === 'number' && !Number.isSafeInteger(value))
      || !['string', 'number'].includes(typeof value) || !/^[1-9]\d*$/.test(String(value))) {
    throw new Error('Invalid record identifier.');
  }
  return String(value);
}

export function unwrapResource(response) {
  if (response.data?.success !== true || response.data.data == null) {
    throw new Error('The server returned an unexpected response. Please try again.');
  }
  return response.data.data;
}

export function unwrapList(response) {
  const data = unwrapResource(response);
  // Day 3 contract is an unpaginated array. Do not silently filter a partial page.
  if (!Array.isArray(data)) throw new Error('The server returned an unexpected list. Please try again.');
  return data;
}

export function getResourceError(error, allowedFields = []) {
  const status = error.response?.status;
  const fields = {};
  if ([400, 422].includes(status) && error.response.data?.data) {
    for (const key of allowedFields) {
      if (typeof error.response.data.data[key] === 'string') fields[key] = error.response.data.data[key];
    }
  }
  let message = 'The request could not be completed. Please try again.';
  if (status === 401) message = 'Your session has expired. Please sign in again.';
  else if (status === 403) message = 'You do not have permission to access this record.';
  else if (status === 404) message = 'The requested resource is not available.';
  else if (status === 429) message = 'Too many requests. Please wait a moment before trying again.';
  else if (status >= 500) message = 'The server is unavailable. Please try again shortly.';
  else if ([400, 409, 422].includes(status) && typeof error.response.data?.message === 'string') message = error.response.data.message;
  else if (!error.response && error.request) message = 'Cannot reach the server. Check your connection and try again.';
  return { message, fields };
}
