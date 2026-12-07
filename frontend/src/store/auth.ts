import { createContext, useContext } from 'react';

/** 登录信息：令牌和权限点 */
export interface AuthState {
  /** 登录令牌，调用接口时放在请求头里 */
  token: string;
  /** 当前用户拥有的权限点，决定显示哪些菜单和按钮 */
  permissions: string[];
}

interface AuthContextValue {
  auth: AuthState | null;
  /** 登录成功后调用，保存令牌和权限点 */
  signIn: (auth: AuthState) => void;
  /** 退出登录 */
  signOut: () => void;
  /** 当前用户是否拥有某个权限点 */
  hasPermission: (permission: string) => boolean;
}

/** 登录信息在浏览器里的保存位置。关掉标签页后失效，下次需要重新登录 */
const STORAGE_KEY = 'voucher-center.auth';

export const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (context === null) {
    throw new Error('useAuth 必须在 AuthProvider 内部使用');
  }
  return context;
}

/** 读取登录令牌，供接口调用使用 */
export function getToken(): string | null {
  return readStorage()?.token ?? null;
}

/** 从浏览器里读出已保存的登录信息；内容损坏时清除 */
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
