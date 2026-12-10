import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import AccountsPage from '@/features/config/pages/AccountsPage';
import { getBookMetadata, listAccounts } from '@/features/config/api';

vi.mock('@/features/config/api', () => ({
  listBooks: vi.fn(),
  getBookMetadata: vi.fn(),
  listAccounts: vi.fn(),
  createAccount: vi.fn(),
  updateAccount: vi.fn(),
  deleteAccount: vi.fn(),
  importAccounts: vi.fn(),
}));

vi.mock('@/shared/auth/auth', () => ({
  useAuth: () => ({ hasPermission: () => true }),
}));

describe('科目清单页', () => {
  it('先选择账套再加载科目并按账套查询', async () => {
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
          accountCode: '1001',
          accountName: '银行存款',
          parentCode: null,
          assistRequired: null,
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    });

    render(
      <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
        <MemoryRouter>
          <AccountsPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('银行存款')).toBeInTheDocument();
    await waitFor(() =>
      expect(listAccounts).toHaveBeenCalledWith({ bookId: 1, page: 1, size: 20 }),
    );
    expect(screen.getByRole('button', { name: '批量导入' })).toBeEnabled();
  });
});
