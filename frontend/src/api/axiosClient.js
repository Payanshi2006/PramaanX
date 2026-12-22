import axios from 'axios';

// Keep ApiResponse<T> intact, including status and field validation errors.
export function createApiClient({
  baseURL = 'http://localhost:8080/api', getToken = () => null, onUnauthorized = () => {},
} = {}) {
  const client = axios.create({ baseURL, timeout: 15000, headers: { Accept: 'application/json' } });
  client.interceptors.request.use((config) => {
    const token = config.skipAuth ? null : getToken();
    if (token) config.headers.set('Authorization', `Bearer ${token}`);
    else config.headers.delete('Authorization');
    return config;
  });
  client.interceptors.response.use((response) => response, (error) => {
    const token = getToken();
    // An old request must not sign out a more recently established session.
    if (error.response?.status === 401 && !error.config?.skipAuth && token
        && error.config?.headers?.get('Authorization') === `Bearer ${token}`) {
      onUnauthorized(error);
    }
    return Promise.reject(error);
  });
  return client;
}

let accessToken = null;
const unauthorizedListeners = new Set();

export function setAccessToken(token) {
  accessToken = typeof token === 'string' && token.trim() ? token.trim() : null;
}

export function subscribeToUnauthorized(listener) {
  unauthorizedListeners.add(listener);
  return () => unauthorizedListeners.delete(listener);
}

const axiosClient = createApiClient({
  baseURL: import.meta.env?.VITE_API_BASE_URL || 'http://localhost:8080/api',
  getToken: () => accessToken,
  onUnauthorized: () => unauthorizedListeners.forEach((listener) => listener()),
});

export default axiosClient;
