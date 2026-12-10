import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import VoucherListPage from '@/features/voucher/pages/VoucherListPage';
import { listVouchers } from '@/features/voucher/api';

vi.mock('@/features/voucher/api', () => ({
  listVouchers: vi.fn(),
}));

vi.mock('@/shared/auth/auth', () => ({
  useAuth: () => ({ hasPermission: () => true }),
}));

describe('凭证查询页', () => {
  it('展示凭证号、金额和推送状态', async () => {
    vi.mocked(listVouchers).mockResolvedValue({
      items: [
        {
          id: 1,
          voucherNo: '记-202612-0001',
          bookCode: 'MOCK001',
          voucherWord: '记',
          postingDate: '2026-12-09',
          totalDebit: 100,
          totalCredit: 100,
          entryCount: 2,
          status: 'GENERATED',
          summary: '贷款放款',
          reversal: false,
          pushStatus: 'SUCCESS',
          extVoucherNo: 'MOCK-1',
          errorMsg: null,
          createTime: '2026-12-09T10:00:00',
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    });

    render(
      <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
        <MemoryRouter>
          <VoucherListPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('记-202612-0001')).toBeInTheDocument();
    expect(screen.getAllByText('100.00')).toHaveLength(2);
    expect(screen.getByText('成功')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '推送任务' })).toBeInTheDocument();
  });
});
