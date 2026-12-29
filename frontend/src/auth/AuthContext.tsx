import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { apiFetch, responseError } from './api';

export interface UserIdentity {
  id: string;
  email: string;
  roles: string[];
}

interface AuthResponse {
  accessToken: string;
  tokenType: 'Bearer';
  expiresIn: number;
  user: UserIdentity;
}

type AuthStatus = 'checking' | 'authenticated' | 'unauthenticated' | 'error';

interface AuthContextValue {
  status: AuthStatus;
  user: UserIdentity | null;
  error: string | null;
  login: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  clearSession: () => void;
  retrySession: () => Promise<void>;
  authenticatedFetch: (path: string, init?: RequestInit) => Promise<Response>;
}

interface AuthState {
  status: AuthStatus;
  accessToken: string | null;
  user: UserIdentity | null;
  error: string | null;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function isUserIdentity(value: unknown): value is UserIdentity {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Record<string, unknown>;
  return typeof candidate.id === 'string'
    && typeof candidate.email === 'string'
    && Array.isArray(candidate.roles)
    && candidate.roles.every((role) => typeof role === 'string');
}

function isAuthResponse(value: unknown): value is AuthResponse {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const candidate = value as Record<string, unknown>;
  return typeof candidate.accessToken === 'string'
    && candidate.tokenType === 'Bearer'
    && typeof candidate.expiresIn === 'number'
    && isUserIdentity(candidate.user);
}

async function requestRefresh(): Promise<AuthResponse | null> {
  const response = await apiFetch('/auth/refresh', {
    method: 'POST',
  });
  if (response.status === 401) {
    return null;
  }
  if (!response.ok) {
    throw new Error(await responseError(response));
  }
  const payload: unknown = await response.json();
  if (!isAuthResponse(payload)) {
    throw new Error('The server returned an invalid session response');
  }
  return payload;
}

function sessionState(response: AuthResponse): AuthState {
  return {
    status: 'authenticated',
    accessToken: response.accessToken,
    user: response.user,
    error: null,
  };
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [state, setState] = useState<AuthState>({
    status: 'checking',
    accessToken: null,
    user: null,
    error: null,
  });
  const refreshPromise = useRef<Promise<AuthResponse | null> | null>(null);

  const refreshSession = useCallback(async () => {
    if (!refreshPromise.current) {
      refreshPromise.current = requestRefresh();
    }
    const pending = refreshPromise.current;
    try {
      return await pending;
    } finally {
      if (refreshPromise.current === pending) {
        refreshPromise.current = null;
      }
    }
  }, []);

  const retrySession = useCallback(async () => {
    setState({ status: 'checking', accessToken: null, user: null, error: null });
    try {
      const response = await refreshSession();
      setState(response
        ? sessionState(response)
        : { status: 'unauthenticated', accessToken: null, user: null, error: null });
    } catch (error) {
      setState({
        status: 'error',
        accessToken: null,
        user: null,
        error: error instanceof Error ? error.message : 'Unable to check your session',
      });
    }
  }, [refreshSession]);

  useEffect(() => {
    let active = true;
    void refreshSession()
      .then((response) => {
        if (active) {
          setState(response
            ? sessionState(response)
            : { status: 'unauthenticated', accessToken: null, user: null, error: null });
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setState({
            status: 'error',
            accessToken: null,
            user: null,
            error: error instanceof Error ? error.message : 'Unable to check your session',
          });
        }
      });
    return () => {
      active = false;
    };
  }, [refreshSession]);

  const login = useCallback(async (email: string, password: string) => {
    const response = await apiFetch('/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password }),
    });
    if (!response.ok) {
      throw new Error(await responseError(response));
    }
    const payload: unknown = await response.json();
    if (!isAuthResponse(payload)) {
      throw new Error('The server returned an invalid session response');
    }
    setState(sessionState(payload));
  }, []);

  const clearSession = useCallback(() => {
    setState({ status: 'unauthenticated', accessToken: null, user: null, error: null });
  }, []);

  const logout = useCallback(async () => {
    const response = await apiFetch('/auth/logout', {
      method: 'POST',
    });
    if (!response.ok) {
      throw new Error(await responseError(response));
    }
    clearSession();
  }, [clearSession]);

  const authenticatedFetch = useCallback(async (path: string, init: RequestInit = {}) => {
    if (!state.accessToken) {
      throw new Error('Your session has expired. Sign in again.');
    }
    const send = (accessToken: string) => {
      const headers = new Headers(init.headers);
      headers.set('Authorization', `Bearer ${accessToken}`);
      return apiFetch(path, {
        ...init,
        headers,
      });
    };

    const response = await send(state.accessToken);
    if (response.status !== 401) {
      return response;
    }

    const refreshed = await refreshSession();
    if (!refreshed) {
      setState({ status: 'unauthenticated', accessToken: null, user: null, error: null });
      throw new Error('Your session has expired. Sign in again.');
    }
    setState(sessionState(refreshed));
    return send(refreshed.accessToken);
  }, [refreshSession, state.accessToken]);

  return (
    <AuthContext.Provider
      value={{
        status: state.status,
        user: state.user,
        error: state.error,
        login,
        logout,
        clearSession,
        retrySession,
        authenticatedFetch,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
