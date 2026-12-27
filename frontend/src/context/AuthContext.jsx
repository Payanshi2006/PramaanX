import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import AuthContext from './authContext.js';
import authApi from '../api/authApi.js';
import { setAccessToken, subscribeToUnauthorized } from '../api/axiosClient.js';
import { createSession, sessionStore } from '../auth/sessionStore.js';
import { requireUser } from '../auth/user.js';

const anonymous = { user: null, status: 'anonymous', expiresAt: null };
const MAX_TIMEOUT = 2147483647;

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState({ ...anonymous, status: 'loading' });
  const [restoreAttempt, setRestoreAttempt] = useState(0);
  const generation = useRef(0);

  const signOut = useCallback((reason = null) => {
    generation.current += 1;
    sessionStore.clear();
    setAccessToken(null);
    setAuth({ ...anonymous, sessionExpired: reason === 'expired' });
  }, []);

  useEffect(() => subscribeToUnauthorized(() => signOut('expired')), [signOut]);

  useEffect(() => {
    const attempt = ++generation.current;
    const controller = new AbortController();
    let active = true;

    async function restore() {
      const saved = sessionStore.read();
      await Promise.resolve();
      if (!active || attempt !== generation.current) return;
      if (!saved) {
        setAccessToken(null);
        setAuth(anonymous);
        return;
      }
      setAuth({ ...anonymous, status: 'loading' });
      setAccessToken(saved.token);
      try {
        const user = requireUser(await authApi.getCurrentUser({ signal: controller.signal }));
        if (active && attempt === generation.current) {
          if (saved.expiresAt <= Date.now()) signOut('expired');
          else setAuth({ user, status: 'authenticated', expiresAt: saved.expiresAt });
        }
      } catch (error) {
        if (!active || attempt !== generation.current) return;
        if ([401, 403].includes(error.response?.status)) signOut('expired');
        else setAuth({ ...anonymous, status: 'unavailable' });
      }
    }

    restore();
    return () => { active = false; controller.abort(); };
  }, [restoreAttempt, signOut]);

  useEffect(() => {
    if (auth.status !== 'authenticated') return;
    let timer;
    const checkExpiry = () => {
      const remaining = auth.expiresAt - Date.now();
      if (remaining <= 0) signOut('expired');
      else timer = setTimeout(checkExpiry, Math.min(remaining, MAX_TIMEOUT));
    };
    timer = setTimeout(checkExpiry, Math.max(0, Math.min(auth.expiresAt - Date.now(), MAX_TIMEOUT)));
    const checkOnFocus = () => {
      clearTimeout(timer);
      checkExpiry();
    };
    window.addEventListener('focus', checkOnFocus);
    return () => { clearTimeout(timer); window.removeEventListener('focus', checkOnFocus); };
  }, [auth.expiresAt, auth.status, signOut]);

  const signIn = useCallback(async (credentials) => {
    const attempt = ++generation.current;
    const data = await authApi.login(credentials);
    const user = requireUser(data.user);
    const session = createSession(data);
    if (attempt !== generation.current) throw new Error('Sign-in was interrupted. Please try again.');
    sessionStore.save(session);
    setAccessToken(session.token);
    setAuth({ user, status: 'authenticated', expiresAt: session.expiresAt });
    return user;
  }, []);

  const retrySession = useCallback(() => {
    setAuth({ ...anonymous, status: 'loading' });
    setRestoreAttempt((attempt) => attempt + 1);
  }, []);

  const value = useMemo(() => ({
    ...auth, isAuthenticated: auth.status === 'authenticated', signIn, signOut, retrySession,
  }), [auth, signIn, signOut, retrySession]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
