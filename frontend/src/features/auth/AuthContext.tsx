import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { getStoredToken, setStoredToken } from '../../shared/api/apiClient';
import * as authApi from './authApi';
import type { LoginPayload, RegisterPayload, UserSummary } from './types';

interface AuthContextValue {
  user: UserSummary | null;
  loading: boolean;
  login: (payload: LoginPayload) => Promise<void>;
  register: (payload: RegisterPayload) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserSummary | null>(null);
  const [loading, setLoading] = useState<boolean>(() => Boolean(getStoredToken()));

  useEffect(() => {
    if (!getStoredToken()) return;

    authApi
      .fetchCurrentUser()
      .then((me) => setUser(me))
      .catch(() => {
        setStoredToken(null);
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, []);

  async function login(payload: LoginPayload) {
    const res = await authApi.login(payload);
    setStoredToken(res.accessToken);
    setUser(res.user);
  }

  async function register(payload: RegisterPayload) {
    const res = await authApi.register(payload);
    setStoredToken(res.accessToken);
    setUser(res.user);
  }

  function logout() {
    setStoredToken(null);
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
