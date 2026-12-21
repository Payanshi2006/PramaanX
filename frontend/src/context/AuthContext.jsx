import { useMemo } from 'react';
import AuthContext from './authContext.js';
import { setAccessToken } from '../api/axiosClient.js';

// Day 1 contract only. Wire real login + /auth/me before enabling protected pages.
// Never derive authorization from the preview UI; the backend must enforce roles.
export function AuthProvider({ children }) {
  const value = useMemo(() => ({
    user: null,
    isAuthenticated: false,
    status: 'not-configured',
    signOut: () => setAccessToken(null),
  }), []);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
