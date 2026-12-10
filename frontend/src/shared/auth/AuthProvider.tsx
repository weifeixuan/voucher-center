import { useCallback, useMemo, useState, type ReactNode } from 'react';
import { AuthContext, clearStorage, readStorage, saveStorage, type AuthState } from './auth';

/** 全局状态：登录信息。租户信息包含在登录用户信息里，由后端从令牌中取得 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [auth, setAuth] = useState<AuthState | null>(readStorage);

  const updateAuth = useCallback((next: AuthState) => {
    saveStorage(next);
    setAuth(next);
  }, []);

  const signIn = updateAuth;

  const signOut = useCallback(() => {
    clearStorage();
    setAuth(null);
  }, []);

  const hasPermission = useCallback(
    (permission: string) => auth?.permissions.includes(permission) ?? false,
    [auth],
  );

  const value = useMemo(
    () => ({ auth, signIn, updateAuth, signOut, hasPermission }),
    [auth, signIn, updateAuth, signOut, hasPermission],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
