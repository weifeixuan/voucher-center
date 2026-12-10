import { act, renderHook } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { useListState } from './useListState';

describe('useListState', () => {
  it('默认从第一页、每页 20 条开始', () => {
    const { result } = renderHook(() => useListState<{ status?: string }>());

    expect(result.current.query).toEqual({ page: 1, size: 20 });
  });

  it('翻页同步更新查询条件和分页配置', () => {
    const { result } = renderHook(() => useListState<{ status?: string }>());

    act(() => result.current.pagination(100).onChange(3, 50));
    expect(result.current.query).toEqual({ page: 3, size: 50 });
    expect(result.current.pagination(100)).toMatchObject({
      current: 3,
      pageSize: 50,
      total: 100,
      showSizeChanger: true,
    });
  });

  it('筛选条件变化时回到第一页', () => {
    const { result } = renderHook(() => useListState<{ status?: string }>());

    act(() => result.current.pagination(100).onChange(3, 20));
    expect(result.current.query).toEqual({ page: 3, size: 20 });

    act(() => result.current.search({ status: 'FAILED' }));
    expect(result.current.query).toEqual({ status: 'FAILED', page: 1, size: 20 });
  });

  it('重置清空筛选条件并回到第一页', () => {
    const { result } = renderHook(() => useListState<{ status?: string }>());

    act(() => {
      result.current.search({ status: 'FAILED' });
      result.current.pagination(100).onChange(2, 50);
    });

    act(() => result.current.reset());
    expect(result.current.query).toEqual({ page: 1, size: 50 });
  });
});
