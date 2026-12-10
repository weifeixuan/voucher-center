import { useAuth } from '@/shared/auth/auth';

/** 当前用户是否拥有某些权限点。前端只负责按权限显示菜单和按钮，真正的把关在后端 */
export function usePermission() {
  const { hasPermission } = useAuth();

  /** 拥有其中任意一个权限点即为 true */
  const hasAny = (...permissions: string[]) => permissions.some(hasPermission);

  return { hasPermission, hasAny };
}
