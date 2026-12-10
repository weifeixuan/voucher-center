import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/shared/auth/auth';

/** 没有登录时跳转到登录页，登录后回到原来要访问的页面 */
export default function RequireAuth({ children }: { children: ReactNode }) {
  const auth = useAuth();
  const location = useLocation();

  if (auth.auth === null) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  if (auth.auth.mustChangePassword && location.pathname !== '/change-password') {
    return <Navigate to="/change-password" replace />;
  }
  return children;
}
