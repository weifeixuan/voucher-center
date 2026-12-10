import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import UsersPage from '@/features/system/pages/UsersPage';
import { listRoles, listUsers } from '@/features/system/api';

vi.mock('@/features/system/api', () => ({
  listUsers: vi.fn(),
  listRoles: vi.fn(),
  createUser: vi.fn(),
  updateUserStatus: vi.fn(),
  resetUserPassword: vi.fn(),
  replaceUserRoles: vi.fn(),
}));

vi.mock('@/shared/auth/auth', () => ({
  useAuth: () => ({ hasPermission: () => true }),
}));

describe('用户管理页', () => {
  it('展示用户角色和可用管理操作', async () => {
    vi.mocked(listUsers).mockResolvedValue({
      items: [
        {
          id: 2,
          username: 'tenant-admin',
          realName: '租户管理员',
          status: 'ENABLED',
          mustChangePassword: false,
          roles: [{ id: 1, roleCode: 'TENANT_ADMIN', roleName: '租户管理员' }],
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    });
    vi.mocked(listRoles).mockResolvedValue({ items: [], total: 0, page: 1, size: 100 });

    render(
      <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
        <MemoryRouter>
          <UsersPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('tenant-admin')).toBeInTheDocument();
    expect(screen.getAllByText('租户管理员').length).toBeGreaterThanOrEqual(2);
    expect(screen.getByRole('button', { name: '编辑角色' })).toBeEnabled();
    expect(screen.getByRole('button', { name: '重置密码' })).toBeEnabled();
    expect(listUsers).toHaveBeenCalledWith({ page: 1, size: 20 });
  });
});
