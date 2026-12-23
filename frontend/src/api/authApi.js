import axiosClient from './axiosClient.js';

function unwrap(response) {
  const envelope = response.data;
  if (envelope?.success !== true || !envelope.data || typeof envelope.data !== 'object') {
    throw new Error('The server returned an unexpected authentication response.');
  }
  return envelope.data;
}

export function createAuthApi(client) {
  return {
    async login({ email, password }) {
      return unwrap(await client.post('/auth/login', {
        email: email.trim().toLowerCase(), password,
      }, { skipAuth: true }));
    },
    async register({ fullName, email, password, role = 'INSTITUTION' }) {
      return unwrap(await client.post('/auth/register', {
        fullName: fullName.trim(), email: email.trim().toLowerCase(), password, role,
      }, { skipAuth: true }));
    },
    async getCurrentUser({ signal } = {}) {
      return unwrap(await client.get('/auth/me', { signal }));
    },
  };
}

export default createAuthApi(axiosClient);
