import { useMemo, useState } from 'react';

/**
 * 列表页的筛选与分页状态。
 * 查询条件和页码放在一起，保证筛选、重置、翻页三处行为一致。
 */
export function useListState<TFilters extends object>(
  initialFilters: TFilters = {} as TFilters,
  initialSize = 20,
) {
  const [filters, setFilters] = useState<TFilters>(initialFilters);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(initialSize);

  const query = useMemo(() => ({ ...filters, page, size }), [filters, page, size]);

  return {
    query,
    search: (values: TFilters) => {
      setFilters(values);
      setPage(1);
    },
    reset: () => {
      setFilters({} as TFilters);
      setPage(1);
    },
    resetPage: () => setPage(1),
    pagination: (total: number) => ({
      current: page,
      pageSize: size,
      total,
      showSizeChanger: true,
      onChange: (nextPage: number, nextSize: number) => {
        setPage(nextPage);
        setSize(nextSize);
      },
    }),
  };
}
