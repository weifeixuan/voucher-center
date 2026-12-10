import type { ReactNode } from 'react';
import type { TableColumnType } from 'antd';
import StatusTag from './StatusTag';
import { formatAmount, formatDateTime } from '@/shared/utils/format';

interface BaseOptions {
  title: string;
  width?: number;
}

/** 普通文本列：空值统一显示 -，可开启省略 */
export function textColumn<T extends object>(
  options: BaseOptions & { dataIndex: keyof T & string; ellipsis?: boolean },
): TableColumnType<T> {
  const { dataIndex, ellipsis, ...base } = options;
  return {
    ...base,
    dataIndex,
    ellipsis,
    render: (value: unknown) =>
      value === null || value === undefined || value === '' ? '-' : (value as ReactNode),
  };
}

/** 状态列：由 StatusTag 统一映射文案和颜色 */
export function statusColumn<T extends object>(
  options: BaseOptions & { value: (row: T) => string | null | undefined },
): TableColumnType<T> {
  const { value, ...base } = options;
  return {
    ...base,
    render: (_, row) => <StatusTag status={value(row)} />,
  };
}

/** 金额列：右对齐、千分位、两位小数 */
export function moneyColumn<T extends object>(
  options: BaseOptions & { value: (row: T) => number | null | undefined },
): TableColumnType<T> {
  const { value, ...base } = options;
  return {
    ...base,
    align: 'right',
    render: (_, row) => formatAmount(value(row)),
  };
}

/** 时间列：统一格式化为 YYYY-MM-DD HH:mm */
export function dateTimeColumn<T extends object>(
  options: BaseOptions & { value: (row: T) => string | null | undefined },
): TableColumnType<T> {
  const { value, ...base } = options;
  return {
    ...base,
    render: (_, row) => formatDateTime(value(row)),
  };
}

/** 操作列：固定在右侧 */
export function actionsColumn<T extends object>(options: {
  width: number;
  fixed?: 'right' | false;
  render: (row: T) => ReactNode;
}): TableColumnType<T> {
  const { width, fixed = 'right', render } = options;
  return {
    title: '操作',
    width,
    fixed: fixed === false ? undefined : fixed,
    render: (_, row) => render(row),
  };
}
