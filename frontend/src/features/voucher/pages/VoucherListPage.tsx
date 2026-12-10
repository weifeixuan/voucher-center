import { Button, Form, Input, Select, type TableColumnsType } from 'antd';
import { useQuery } from '@tanstack/react-query';
import { useNavigate, useSearchParams } from 'react-router-dom';
import PageHeader from '@/shared/components/PageHeader';
import ErrorState from '@/shared/components/ErrorState';
import FilterBar from '@/shared/components/FilterBar';
import DataTable from '@/shared/components/DataTable';
import {
  actionsColumn,
  moneyColumn,
  statusColumn,
  textColumn,
} from '@/shared/components/columns';
import { useListState } from '@/shared/hooks/useListState';
import { usePermission } from '@/shared/hooks/usePermission';
import { listVouchers } from '@/features/voucher/api';
import type { VoucherListItem, VoucherQuery } from '@/features/voucher/types';

interface FilterValues {
  bookCode?: string;
  voucherNo?: string;
  status?: string;
  postingDateFrom?: string;
  postingDateTo?: string;
}

const columns: TableColumnsType<VoucherListItem> = [
  textColumn<VoucherListItem>({ title: '凭证号', dataIndex: 'voucherNo', width: 180 }),
  textColumn<VoucherListItem>({ title: '账套', dataIndex: 'bookCode', width: 130 }),
  textColumn<VoucherListItem>({ title: '凭证字', dataIndex: 'voucherWord', width: 80 }),
  textColumn<VoucherListItem>({ title: '记账日期', dataIndex: 'postingDate', width: 120 }),
  moneyColumn<VoucherListItem>({ title: '借方合计', width: 130, value: (row) => row.totalDebit }),
  moneyColumn<VoucherListItem>({ title: '贷方合计', width: 130, value: (row) => row.totalCredit }),
  textColumn<VoucherListItem>({ title: '分录数', dataIndex: 'entryCount', width: 90 }),
  statusColumn<VoucherListItem>({ title: '凭证状态', width: 100, value: (row) => row.status }),
  statusColumn<VoucherListItem>({
    title: '推送状态',
    width: 110,
    value: (row) => row.pushStatus,
  }),
  textColumn<VoucherListItem>({
    title: '摘要',
    dataIndex: 'summary',
    width: 220,
    ellipsis: true,
  }),
];

export default function VoucherListPage() {
  const [searchParams] = useSearchParams();
  const list = useListState<FilterValues>({
    voucherNo: searchParams.get('voucherNo') ?? undefined,
  });
  const navigate = useNavigate();
  const { hasPermission } = usePermission();
  const query: VoucherQuery = list.query;
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['vouchers', query],
    queryFn: () => listVouchers(query),
  });

  const columnsWithActions: TableColumnsType<VoucherListItem> = hasPermission('push:view')
    ? [
        ...columns,
        actionsColumn<VoucherListItem>({
          width: 110,
          render: (row) => (
            <Button
              size="small"
              onClick={(event) => {
                event.stopPropagation();
                navigate(`/push-tasks?voucherNo=${encodeURIComponent(row.voucherNo)}`);
              }}
            >
              推送任务
            </Button>
          ),
        }),
      ]
    : columns;

  return (
    <div>
      <PageHeader title="凭证查询" />
      <FilterBar<FilterValues> onSearch={list.search} onReset={list.reset}>
        <Form.Item name="bookCode" label="账套">
          <Input allowClear placeholder="MOCK001" />
        </Form.Item>
        <Form.Item name="voucherNo" label="凭证号">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="status" label="状态">
          <Select
            allowClear
            style={{ width: 130 }}
            options={[
              { value: 'GENERATED', label: '已生成' },
              { value: 'VOIDED', label: '已作废' },
              { value: 'REVERSED', label: '已冲销' },
            ]}
          />
        </Form.Item>
        <Form.Item name="postingDateFrom" label="记账日期从">
          <Input type="date" />
        </Form.Item>
        <Form.Item name="postingDateTo" label="到">
          <Input type="date" />
        </Form.Item>
      </FilterBar>
      {error !== null ? (
        <ErrorState error={error} onRetry={() => refetch()} />
      ) : (
        <DataTable
          rowKey="id"
          loading={isLoading}
          columns={columnsWithActions}
          dataSource={data?.items ?? []}
          emptyText="没有符合条件的凭证"
          onRow={(row) => ({ onClick: () => navigate(`/vouchers/${row.id}`) })}
          pagination={list.pagination(data?.total ?? 0)}
        />
      )}
    </div>
  );
}
