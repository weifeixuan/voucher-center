import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import BooksPage from '@/features/config/pages/BooksPage';
import { getBookMetadata, listBooks } from '@/features/config/api';

vi.mock('@/features/config/api', () => ({
  listBooks: vi.fn(),
  getBookMetadata: vi.fn(),
  createBook: vi.fn(),
  updateBook: vi.fn(),
}));

vi.mock('@/shared/auth/auth', () => ({
  useAuth: () => ({ hasPermission: () => true }),
}));

describe('账套管理页', () => {
  it('展示后端枚举中文并提交筛选条件', async () => {
    vi.mocked(getBookMetadata).mockResolvedValue({
      targetSystems: [{ code: 'MOCK', desc: '模拟下游' }],
      books: [],
    });
    vi.mocked(listBooks).mockResolvedValue({
      items: [
        {
          id: 1,
          bookCode: 'MOCK001',
          bookName: '模拟账套',
          targetSystem: 'MOCK',
          targetSystemDesc: '模拟下游',
          status: 'ENABLED',
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    });

    render(
      <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
        <MemoryRouter>
          <BooksPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('模拟账套')).toBeInTheDocument();
    expect(screen.getByText('模拟下游')).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText('账套编码'), { target: { value: 'MOCK' } });
    fireEvent.click(screen.getByRole('button', { name: /查\s*询/ }));
    await waitFor(() =>
      expect(listBooks).toHaveBeenLastCalledWith({
        page: 1,
        size: 20,
        bookCode: 'MOCK',
      }),
    );
  });
});
