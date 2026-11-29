import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authApi } from '../api/services';
import { getToken, setToken } from '../api/client';

const AuthContext = createContext(null);
const USER_KEY = 'cv_user';

function decodeJwt(token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(
      atob(payload)
        .split('')
        .map((c) => `%${`00${c.charCodeAt(0).toString(16)}`.slice(-2)}`)
        .join(''),
    );
    return JSON.parse(json);
  } catch {
    return null;
  }
}

function loadSession() {
  const token = getToken();
  if (!token) return null;
  const claims = decodeJwt(token);
  if (!claims || !claims.exp || claims.exp * 1000 <= Date.now()) {
    setToken(null);
    return null;
  }
  let user = null;
  try {
    user = JSON.parse(localStorage.getItem(USER_KEY) || 'null');
  } catch {
    /* ignore */
  }
  if (!user) {
    user = { id: Number(claims.sub), email: claims.email, institutionName: claims.name, role: claims.role };
  }
  return { token, claims, user };
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(loadSession);
  const [sessionExpired, setSessionExpired] = useState(false);

  const logout = useCallback((reason) => {
    setToken(null);
    try {
      localStorage.removeItem(USER_KEY);
    } catch {
      /* ignore */
    }
    setSession(null);
    setSessionExpired(reason === 'expired');
  }, []);

  const login = useCallback(async (email, password) => {
    const res = await authApi.login(email, password);
    setToken(res.token);
    localStorage.setItem(USER_KEY, JSON.stringify(res.user));
    setSession({ token: res.token, claims: decodeJwt(res.token), user: res.user });
    setSessionExpired(false);
    return res.user;
  }, []);

  // Backend said 401 -> the token is no longer accepted.
  useEffect(() => {
    const onUnauthorized = () => logout('expired');
    window.addEventListener('cv:unauthorized', onUnauthorized);
    return () => window.removeEventListener('cv:unauthorized', onUnauthorized);
  }, [logout]);

  // Log out automatically when the JWT expires (backend issues 60-minute tokens).
  useEffect(() => {
    if (!session?.claims?.exp) return undefined;
    const ms = session.claims.exp * 1000 - Date.now();
    const t = setTimeout(() => logout('expired'), Math.max(ms, 0));
    return () => clearTimeout(t);
  }, [session, logout]);

  const value = useMemo(() => {
    const role = session?.user?.role;
    return {
      isAuthenticated: !!session,
      user: session?.user || null,
      role,
      isAdmin: role === 'ADMIN',
      isInstitution: role === 'INSTITUTION',
      expiresAt: session?.claims?.exp ? new Date(session.claims.exp * 1000) : null,
      sessionExpired,
      clearExpired: () => setSessionExpired(false),
      login,
      logout,
    };
  }, [session, sessionExpired, login, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
}
