import { fireEvent, render, screen } from '@testing-library/react';
import { Form, Input } from 'antd';
import { describe, expect, it, vi } from 'vitest';
import FilterBar from './FilterBar';

interface FilterValues {
  status?: string;
}

describe('FilterBar', () => {
  it('重置时清空表单并通知调用方', () => {
    const onReset = vi.fn();

    render(
      <FilterBar<FilterValues> onSearch={() => undefined} onReset={onReset}>
        <Form.Item name="status" label="状态">
          <Input />
        </Form.Item>
      </FilterBar>,
    );

    const input = screen.getByLabelText('状态');
    fireEvent.change(input, { target: { value: 'FAILED' } });
    expect(input).toHaveValue('FAILED');

    fireEvent.click(screen.getByRole('button', { name: /重\s*置/ }));
    expect(screen.getByLabelText('状态')).toHaveValue('');
    expect(onReset).toHaveBeenCalledTimes(1);
  });
});
