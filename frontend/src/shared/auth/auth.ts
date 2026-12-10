import { createContext, useContext } from 'react';

/** 登录信息：令牌和权限点 */
export interface AuthState {
  token: string;
  userType: 'PLATFORM' | 'TENANT';
  realName: string;
  mustChangePassword: boolean;
  permissions: string[];
  tenantId: number | null;
}

interface AuthContextValue {
  auth: AuthState | null;
  signIn: (auth: AuthState) => void;
  updateAuth: (auth: AuthState) => void;
  signOut: () => void;
  hasPermission: (permission: string) => boolean;
}

const STORAGE_KEY = 'voucher-center.auth';

export const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (context === null) {
    throw new Error('useAuth 必须在 AuthProvider 内部使用');
  }
  return context;
}

export function getToken(): string | null {
  return readStorage()?.token ?? null;
}

export function readStorage(): AuthState | null {
  const raw = sessionStorage.getItem(STORAGE_KEY);
  if (raw === null) {
    return null;
  }
  try {
    return JSON.parse(raw) as AuthState;
  } catch {
    sessionStorage.removeItem(STORAGE_KEY);
    return null;
  }
}

export function saveStorage(auth: AuthState): void {
  sessionStorage.setItem(STORAGE_KEY, JSON.stringify(auth));
}

export function clearStorage(): void {
  sessionStorage.removeItem(STORAGE_KEY);
}
