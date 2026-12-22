export const SESSION_KEY = 'pramaanx.auth.v1';

function validSession(session, now = Date.now()) {
  return session && typeof session.token === 'string' && session.token.trim().length > 0
    && Number.isSafeInteger(session.expiresAt) && session.expiresAt > now;
}

export function createSession({ token, tokenType, expiresInMs }, now = Date.now()) {
  const expiresAt = now + expiresInMs;
  if (typeof tokenType !== 'string' || tokenType.toLowerCase() !== 'bearer'
      || !Number.isSafeInteger(expiresInMs) || expiresInMs <= 0
      || !validSession({ token, expiresAt }, now)) {
    throw new Error('The server returned an invalid login session.');
  }
  return { token: token.trim(), expiresAt };
}

// Persist only the token and its deadline. User/role always comes from the API.
export function createSessionStore(storage) {
  let memory = null;
  let persistenceAvailable = Boolean(storage);
  return {
    read() {
      if (persistenceAvailable) {
        let stored;
        try { stored = storage.getItem(SESSION_KEY); }
        catch { persistenceAvailable = false; }
        if (persistenceAvailable) {
          try { memory = JSON.parse(stored || 'null'); }
          catch { memory = null; }
        }
      }
      if (!validSession(memory)) {
        this.clear();
        return null;
      }
      return { token: memory.token, expiresAt: memory.expiresAt };
    },
    save(session) {
      if (!validSession(session)) throw new Error('Cannot save an expired or invalid session.');
      memory = { token: session.token, expiresAt: session.expiresAt };
      if (persistenceAvailable) {
        try { storage.setItem(SESSION_KEY, JSON.stringify(memory)); }
        catch {
          persistenceAvailable = false;
          try { storage.removeItem(SESSION_KEY); } catch { /* Storage may be blocked. */ }
        }
      }
    },
    clear() {
      memory = null;
      try { storage?.removeItem(SESSION_KEY); } catch { /* Storage may be unavailable. */ }
    },
  };
}

function browserStorage() {
  try { return globalThis.sessionStorage; } catch { return undefined; }
}

export const sessionStore = createSessionStore(browserStorage());
