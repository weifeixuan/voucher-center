import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import ErrorState from '@/shared/components/ErrorState';
import { ApiError } from '@/shared/api/client';

describe('ErrorState', () => {
  it('403 展示无权限结果页', () => {
    render(<ErrorState error={new ApiError('FORBIDDEN', '没有操作权限')} />);
    expect(screen.getByText('没有操作权限')).toBeInTheDocument();
  });

  it('普通错误展示重试按钮', () => {
    const retry = vi.fn();
    render(<ErrorState error={new Error('网络异常')} onRetry={retry} />);

    fireEvent.click(screen.getByRole('button', { name: '重 试' }));
    expect(retry).toHaveBeenCalled();
  });
});
