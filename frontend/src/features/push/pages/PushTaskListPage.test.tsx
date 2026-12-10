import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { Modal } from 'antd';
import { describe, expect, it, vi } from 'vitest';
import PushTaskListPage from '@/features/push/pages/PushTaskListPage';
import { listPushTasks, retryPushTask } from '@/features/push/api';

vi.mock('@/features/push/api', () => ({
  listPushTasks: vi.fn(),
  retryPushTask: vi.fn(),
}));

vi.mock('@/shared/auth/auth', () => ({
  useAuth: () => ({ hasPermission: () => true }),
}));

describe('推送监控页', () => {
  it('展示推送状态和失败原因', async () => {
    const confirm = vi.spyOn(Modal, 'confirm').mockImplementation((config) => {
      config.onOk?.();
      return { destroy: vi.fn(), update: vi.fn() } as never;
    });
    vi.mocked(listPushTasks).mockResolvedValue({
      items: [
        {
          id: 1,
          voucherId: 2,
          voucherNo: '记-202612-0002',
          bookCode: 'MOCK001',
          status: 'FAILED',
          attemptCount: 3,
          nextRetryTime: null,
          extVoucherNo: null,
          extVoucherId: null,
          errorCode: 'DOWNSTREAM_DOWN',
          errorMsg: '下游超时',
          lastAttemptTime: '2026-12-09T10:00:00',
          pushTime: null,
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    });

    render(
      <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
        <MemoryRouter>
          <PushTaskListPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('记-202612-0002')).toBeInTheDocument();
    expect(screen.getByText('下游超时')).toBeInTheDocument();
    const retryButton = screen.getByRole('button', { name: '重 试' });
    expect(retryButton).toBeEnabled();
    fireEvent.click(retryButton);
    await waitFor(() =>
      expect(retryPushTask).toHaveBeenCalledWith(1, expect.anything()),
    );
    expect(confirm).toHaveBeenCalled();
  });
});
