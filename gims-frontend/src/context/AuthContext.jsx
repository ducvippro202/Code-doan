import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { TOKEN_STORAGE_KEY, USER_STORAGE_KEY } from '../api/axiosClient';
import { authApi } from '../api/gimsApi';

const AuthContext = createContext(null);

function loadStoredUser() {
  try {
    const token = localStorage.getItem(TOKEN_STORAGE_KEY);
    const rawUser = localStorage.getItem(USER_STORAGE_KEY);
    if (token && rawUser) {
      return JSON.parse(rawUser);
    }
  } catch {
    // ignore corrupted storage
  }
  return null;
}

export function AuthProvider({ children }) {
  const [currentUser, setCurrentUser] = useState(loadStoredUser);
  const [initializing, setInitializing] = useState(() => Boolean(localStorage.getItem(TOKEN_STORAGE_KEY)));

  const clearSession = useCallback(() => {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
    setCurrentUser(null);
  }, []);

  useEffect(() => {
    const token = localStorage.getItem(TOKEN_STORAGE_KEY);
    if (!token) {
      setInitializing(false);
      return;
    }

    let cancelled = false;
    authApi
      .me()
      .then((profile) => {
        if (!cancelled && profile) {
          localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(profile));
          setCurrentUser(profile);
        }
      })
      .catch(() => {
        if (!cancelled) {
          clearSession();
        }
      })
      .finally(() => {
        if (!cancelled) {
          setInitializing(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [clearSession]);

  useEffect(() => {
    const handleUnauthorized = () => {
      clearSession();
    };
    window.addEventListener('gims:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('gims:unauthorized', handleUnauthorized);
  }, [clearSession]);

  const login = useCallback(async ({ username, password, role }) => {
    const data = await authApi.login({ username, password, role });
    if (!data?.token) {
      throw new Error('Phản hồi đăng nhập không hợp lệ');
    }
    const { token, ...profile } = data;
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(profile));
    setCurrentUser(profile);
    return profile;
  }, []);

  const refreshProfile = useCallback(async () => {
    const profile = await authApi.me();
    if (profile) {
      localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(profile));
      setCurrentUser(profile);
    }
    return profile;
  }, []);

  const logout = useCallback(async () => {
    try {
      if (localStorage.getItem(TOKEN_STORAGE_KEY)) {
        await authApi.logout();
      }
    } catch {
      // Bỏ qua lỗi mạng/token đã hết hạn để luôn dọn phiên phía client
    } finally {
      clearSession();
    }
  }, [clearSession]);

  return (
    <AuthContext.Provider value={{ currentUser, initializing, login, logout, refreshProfile }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth phải được dùng bên trong AuthProvider');
  }
  return ctx;
}
