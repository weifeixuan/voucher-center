import { beforeEach, describe, expect, it, vi } from 'vitest';
import { request } from '@/shared/api/client';
import { saveStorage } from '@/shared/auth/auth';

describe('request', () => {
  beforeEach(() => {
    sessionStorage.clear();
    vi.restoreAllMocks();
  });

  it('401 清除登录态并跳转登录页', async () => {
    saveStorage({
      token: 'token-1',
      userType: 'TENANT',
      realName: '租户管理员',
      mustChangePassword: false,
      permissions: ['event:view'],
      tenantId: 1,
    });
    const assign = vi.fn();
    Object.defineProperty(window, 'location', {
      configurable: true,
      value: { origin: 'http://localhost', pathname: '/events', assign },
    });
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        status: 401,
        ok: false,
        json: async () => ({
          code: 'UNAUTHORIZED',
          message: '未登录或令牌无效',
          data: null,
        }),
      }),
    );

    await expect(request('/events')).rejects.toThrow('未登录或令牌无效');
    expect(sessionStorage.getItem('voucher-center.auth')).toBeNull();
    expect(assign).toHaveBeenCalledWith('/login');
  });
});
