import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import TemplatesPage from '@/features/config/pages/TemplatesPage';
import { getBookMetadata, listTemplates } from '@/features/config/api';
import { getEventMetadata } from '@/features/event/api';

vi.mock('@/features/config/api', () => ({
  listTemplates: vi.fn(),
  getBookMetadata: vi.fn(),
  listAccounts: vi.fn(),
  getTemplate: vi.fn(),
  createTemplate: vi.fn(),
  updateTemplate: vi.fn(),
  publishTemplate: vi.fn(),
  disableTemplate: vi.fn(),
  newTemplateVersion: vi.fn(),
  trialTemplate: vi.fn(),
}));

vi.mock('@/features/event/api', () => ({
  getEventMetadata: vi.fn(),
}));

vi.mock('@/shared/auth/auth', () => ({
  useAuth: () => ({ hasPermission: () => true }),
}));

describe('模板管理页', () => {
  it('展示模板列表并可打开结构化规则编辑器', async () => {
    vi.mocked(listTemplates).mockResolvedValue({
      items: [
        {
          id: 1,
          templateCode: 'LOAN_DISBURSED',
          templateName: '贷款放款',
          version: 1,
          bizModelCode: 'LOAN',
          bizModelDesc: '贷款',
          eventTypeCode: 'DISBURSED',
          eventTypeDesc: '放款',
          acctBookId: 1,
          voucherWord: '记',
          priority: 0,
          summaryTemplate: '贷款放款',
          status: 'PUBLISHED',
        },
      ],
      total: 1,
      page: 1,
      size: 20,
    });
    vi.mocked(getBookMetadata).mockResolvedValue({
      targetSystems: [],
      books: [{ id: 1, bookCode: 'MOCK001', bookName: '模拟账套' }],
    });
    vi.mocked(getEventMetadata).mockResolvedValue({
      bizModels: [{ code: 'LOAN', desc: '贷款' }],
      eventTypes: [{ code: 'DISBURSED', desc: '放款' }],
    });

    render(
      <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
        <MemoryRouter>
          <TemplatesPage />
        </MemoryRouter>
      </QueryClientProvider>,
    );

    expect(await screen.findByText('LOAN_DISBURSED')).toBeInTheDocument();
    expect(screen.getByText('贷款（LOAN）')).toBeInTheDocument();
    expect(screen.getByText('放款（DISBURSED）')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: '新建模板' }));
    expect(await screen.findByText('分录规则')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '新增规则' })).toBeInTheDocument();
  });
});
