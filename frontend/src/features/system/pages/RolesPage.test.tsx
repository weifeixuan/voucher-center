import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import RolesPage from '@/features/system/pages/RolesPage';
import { listRoles } from '@/features/system/api';

vi.mock('@/features/system/api', () => ({
  listRoles: vi.fn(),
  createRole: vi.fn(),
  replaceRolePermissions: vi.fn(),
}));

vi.mock('@/shared/auth/auth', () => ({
  useAuth: () => ({ hasPermission: () => true }),
}));

describe('角色管理页', () => {
  it('内置角色仍可查看但禁止编辑权限', async () => {
    vi.mocked(listRoles).mockResolvedValue({
      items: [
        {
          id: 1,
          roleCode: 'TENANT_ADMIN',
          roleName: '租户管理员',
          builtIn: true,
          permissions: ['system:user:view'],
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    });

    render(
      <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
        <MemoryRouter>
          <RolesPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('TENANT_ADMIN')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '编辑权限' })).toBeDisabled();
    expect(screen.getByRole('button', { name: '新建角色' })).toBeEnabled();
  });
});
