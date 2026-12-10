import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import EventListPage from '@/features/event/pages/EventListPage';
import { getEventMetadata, listEvents } from '@/features/event/api';

vi.mock('@/features/event/api', () => ({
  listEvents: vi.fn(),
  getEventMetadata: vi.fn(),
}));

describe('事件查询页', () => {
  it('展示业务模型和事件类型的中文说明', async () => {
    vi.mocked(getEventMetadata).mockResolvedValue({
      bizModels: [{ code: 'LOAN', desc: '贷款' }],
      eventTypes: [{ code: 'DISBURSED', desc: '放款' }],
    });
    vi.mocked(listEvents).mockResolvedValue({
      items: [
        {
          id: 1,
          sourceSystem: 'loan-core',
          sourceEventNo: 'E001',
          bizModel: 'LOAN',
          bizModelDesc: '贷款',
          eventType: 'DISBURSED',
          eventTypeDesc: '放款',
          bookCode: 'MOCK001',
          bizDate: '2026-12-09',
          status: 'GENERATED',
          matchedTemplateId: 1,
          voucherNo: '记-202612-0001',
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
          <EventListPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('贷款（LOAN）')).toBeInTheDocument();
    expect(screen.getByText('放款（DISBURSED）')).toBeInTheDocument();
    expect(listEvents).toHaveBeenCalledWith({ page: 1, size: 20 });
  });

  it('按来源事件号筛选并回到第一页', async () => {
    vi.mocked(getEventMetadata).mockResolvedValue({
      bizModels: [],
      eventTypes: [],
    });
    vi.mocked(listEvents).mockResolvedValue({
      items: [],
      total: 0,
      page: 1,
      size: 20,
    });
    render(
      <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
        <MemoryRouter>
          <EventListPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    fireEvent.change(screen.getByLabelText('来源事件号'), {
      target: { value: 'E20261206000001' },
    });
    fireEvent.click(screen.getByRole('button', { name: '查 询' }));

    await waitFor(() =>
      expect(listEvents).toHaveBeenLastCalledWith({
        page: 1,
        size: 20,
        sourceEventNo: 'E20261206000001',
      }),
    );
  });
});
