import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import TenantsPage from '@/features/system/pages/TenantsPage';
import { listTenants } from '@/features/system/api';

vi.mock('@/features/system/api', () => ({
  listTenants: vi.fn(),
  createTenant: vi.fn(),
  updateTenantStatus: vi.fn(),
}));

const auth = vi.hoisted(() => ({ canManage: true }));
vi.mock('@/shared/auth/auth', () => ({
  useAuth: () => ({ hasPermission: () => auth.canManage }),
}));

function renderPage() {
  return render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <MemoryRouter>
        <TenantsPage />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('租户管理页', () => {
  it('展示租户并提交筛选条件', async () => {
    vi.mocked(listTenants).mockResolvedValue({
      items: [
        {
          id: 1,
          tenantCode: 'T001',
          tenantName: '测试租户',
          status: 'ENABLED',
          createTime: '2026-12-10T10:00:00',
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    });
    renderPage();

    expect(await screen.findByText('测试租户')).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText('租户编码'), { target: { value: 'T001' } });
    fireEvent.click(screen.getByRole('button', { name: /查\s*询/ }));

    await waitFor(() =>
      expect(listTenants).toHaveBeenLastCalledWith({
        page: 1,
        size: 20,
        tenantCode: 'T001',
      }),
    );
    expect(screen.getByRole('button', { name: '开通租户' })).toBeEnabled();
  });

  it('没有管理权限时隐藏开通和启停操作', async () => {
    auth.canManage = false;
    vi.mocked(listTenants).mockResolvedValue({ items: [], total: 0, page: 1, size: 20 });
    renderPage();

    await screen.findByText('没有符合条件的租户');
    expect(screen.queryByRole('button', { name: '开通租户' })).not.toBeInTheDocument();
  });
});
