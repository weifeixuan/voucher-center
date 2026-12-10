import { Table, type TableProps } from 'antd';
import EmptyState from './EmptyState';

interface DataTableProps<T> extends Omit<TableProps<T>, 'scroll'> {
  /** 空数据提示文案 */
  emptyText?: string;
  /** 传 false 表示不启用横向滚动（列少的窄表） */
  scroll?: TableProps<T>['scroll'] | false;
}

/**
 * 列表表格统一封装：默认横向滚动、空态文案、列宽由各页声明。
 * 其余 TableProps 原样透传，不隐藏 rowKey/onRow/columns 等业务能力。
 */
export default function DataTable<T extends object>({
  emptyText = '暂无数据',
  scroll,
  ...rest
}: DataTableProps<T>) {
  return (
    <Table<T>
      scroll={scroll === false ? undefined : (scroll ?? { x: 'max-content' })}
      locale={{ emptyText: <EmptyState description={emptyText} /> }}
      {...rest}
    />
  );
}
