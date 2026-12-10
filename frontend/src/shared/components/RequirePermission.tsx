import { Result } from 'antd';
import type { ReactNode } from 'react';
import { useAuth } from '@/shared/auth/auth';

export default function RequirePermission({
  permission,
  children,
}: {
  permission: string;
  children: ReactNode;
}) {
  const { hasPermission } = useAuth();
  if (!hasPermission(permission)) {
    return <Result status="403" title="403" subTitle="当前账号没有访问该页面的权限" />;
  }
  return children;
}
