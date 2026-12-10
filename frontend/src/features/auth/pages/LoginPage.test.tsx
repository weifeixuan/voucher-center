import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import LoginPage from '@/features/auth/pages/LoginPage';
import { AuthProvider } from '@/shared/auth/AuthProvider';
import { login } from '@/features/auth/api';

vi.mock('@/features/auth/api', () => ({
  login: vi.fn(),
  changePassword: vi.fn(),
}));

describe('登录页', () => {
  beforeEach(() => {
    sessionStorage.clear();
    vi.clearAllMocks();
  });

  it('显示用户名、密码输入框和登录按钮', () => {
    render(
      <MemoryRouter>
        <AuthProvider>
          <LoginPage />
        </AuthProvider>
      </MemoryRouter>,
    );

    expect(screen.getByText('业务凭证中台')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '登 录' })).toBeInTheDocument();
  });

  it('登录成功后保存令牌和权限', async () => {
    vi.mocked(login).mockResolvedValue({
      accessToken: 'token-1',
      userType: 'TENANT',
      realName: '租户管理员',
      mustChangePassword: false,
      permissions: ['event:view'],
      tenantId: 1,
    });
    render(
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <LoginPage />
        </AuthProvider>
      </MemoryRouter>,
    );

    fireEvent.change(screen.getByLabelText('用户名'), {
      target: { value: 'tenant-admin' },
    });
    fireEvent.change(screen.getByLabelText('密码'), {
      target: { value: 'admin123' },
    });
    fireEvent.click(screen.getByRole('button', { name: '登 录' }));

    await waitFor(() =>
      expect(login).toHaveBeenCalledWith('tenant-admin', 'admin123'),
    );
    expect(sessionStorage.getItem('voucher-center.auth')).toContain('token-1');
  });

  it('登录失败展示后端消息', async () => {
    vi.mocked(login).mockRejectedValue(new Error('用户名或密码错误'));
    render(
      <MemoryRouter>
        <AuthProvider>
          <LoginPage />
        </AuthProvider>
      </MemoryRouter>,
    );

    fireEvent.change(screen.getByLabelText('用户名'), {
      target: { value: 'tenant-admin' },
    });
    fireEvent.change(screen.getByLabelText('密码'), {
      target: { value: 'wrong' },
    });
    fireEvent.click(screen.getByRole('button', { name: '登 录' }));

    expect(await screen.findByText('用户名或密码错误')).toBeInTheDocument();
  });
});
