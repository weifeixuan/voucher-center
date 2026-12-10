import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import RoutesPage from '@/features/config/pages/RoutesPage';
import { getBookMetadata, listAccounts, listRoutes } from '@/features/config/api';

vi.mock('@/features/config/api', () => ({
  listBooks: vi.fn(),
  getBookMetadata: vi.fn(),
  listAccounts: vi.fn(),
  listRoutes: vi.fn(),
  createRoute: vi.fn(),
  updateRoute: vi.fn(),
  deleteRoute: vi.fn(),
}));

vi.mock('@/shared/auth/auth', () => ({
  useAuth: () => ({ hasPermission: () => true }),
}));

describe('科目路由页', () => {
  it('展示路由并使用当前账套科目选择器', async () => {
    vi.mocked(getBookMetadata).mockResolvedValue({
      targetSystems: [],
      books: [
        {
          id: 1,
          bookCode: 'MOCK001',
          bookName: '模拟账套',
        },
      ],
    });
    vi.mocked(listAccounts).mockResolvedValue({
      items: [
        {
          id: 1,
          accountCode: '1122',
          accountName: '个人消费贷',
          parentCode: null,
          assistRequired: null,
        },
      ],
      total: 1,
      page: 1,
      size: 100,
    });
    vi.mocked(listRoutes).mockResolvedValue({
      items: [
        {
          id: 1,
          routeDimCode: 'PRODUCT',
          dimValueCode: 'P01',
          accountCode: '1122',
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    });

    render(
      <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
        <MemoryRouter>
          <RoutesPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('P01')).toBeInTheDocument();
    await waitFor(() =>
      expect(listAccounts).toHaveBeenCalledWith({ bookId: 1, page: 1, size: 100 }),
    );
    fireEvent.click(screen.getByRole('button', { name: '新建路由' }));
    expect(await screen.findByText('从当前账套科目清单选择')).toBeInTheDocument();
  });
});
