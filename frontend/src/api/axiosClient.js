import axios from 'axios';

// In memory only. Authentication integration will supply the server-issued JWT.
// Keep ApiResponse<T> intact: callers read response.data.data on success.
export function createApiClient({ baseURL = 'http://localhost:8080/api', getToken = () => null } = {}) {
  const client = axios.create({ baseURL, timeout: 15000, headers: { Accept: 'application/json' } });
  client.interceptors.request.use((config) => {
    const token = getToken();
    if (token) config.headers.set('Authorization', `Bearer ${token}`);
    return config;
  });
  // Preserve Axios errors (status, response envelope, validation data and cancellation).
  return client;
}

let accessToken = null;
export function setAccessToken(token) {
  accessToken = typeof token === 'string' && token.trim() ? token.trim() : null;
}

const axiosClient = createApiClient({
  baseURL: import.meta.env?.VITE_API_BASE_URL || 'http://localhost:8080/api',
  getToken: () => accessToken,
});

export default axiosClient;
