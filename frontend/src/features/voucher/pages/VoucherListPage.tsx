import { Button, Form, Input, Select, Space, Table, type TableColumnsType } from 'antd';
import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate, useSearchParams } from 'react-router-dom';
import PageHeader from '@/shared/components/PageHeader';
import EmptyState from '@/shared/components/EmptyState';
import ErrorState from '@/shared/components/ErrorState';
import StatusTag from '@/shared/components/StatusTag';
import { usePagination } from '@/shared/hooks/usePagination';
import { usePermission } from '@/shared/hooks/usePermission';
import { listVouchers } from '@/features/voucher/api';
import type { VoucherListItem, VoucherQuery } from '@/features/voucher/types';
import { formatAmount } from '@/shared/utils/format';

interface FilterValues {
  bookCode?: string;
  voucherNo?: string;
  status?: string;
  postingDateFrom?: string;
  postingDateTo?: string;
}

const columns: TableColumnsType<VoucherListItem> = [
  { title: '凭证号', dataIndex: 'voucherNo', width: 180 },
  { title: '账套', dataIndex: 'bookCode', width: 130 },
  { title: '凭证字', dataIndex: 'voucherWord', width: 80 },
  { title: '记账日期', dataIndex: 'postingDate', width: 120 },
  {
    title: '借方合计',
    dataIndex: 'totalDebit',
    width: 130,
    align: 'right',
    render: (value: number) => formatAmount(value),
  },
  {
    title: '贷方合计',
    dataIndex: 'totalCredit',
    width: 130,
    align: 'right',
    render: (value: number) => formatAmount(value),
  },
  { title: '分录数', dataIndex: 'entryCount', width: 90 },
  { title: '凭证状态', width: 100, render: (_, row) => <StatusTag status={row.status} /> },
  { title: '推送状态', width: 110, render: (_, row) => <StatusTag status={row.pushStatus} /> },
  { title: '摘要', dataIndex: 'summary', width: 220, ellipsis: true },
];

export default function VoucherListPage() {
  const [searchParams] = useSearchParams();
  const [filters, setFilters] = useState<FilterValues>(() => ({
    voucherNo: searchParams.get('voucherNo') ?? undefined,
  }));
  const pagination = usePagination();
  const navigate = useNavigate();
  const { hasPermission } = usePermission();
  const query: VoucherQuery = { ...filters, page: pagination.page, size: pagination.size };
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['vouchers', query],
    queryFn: () => listVouchers(query),
  });

  const handleSearch = (values: FilterValues) => {
    setFilters(values);
    pagination.resetPage();
  };
  const columnsWithActions: TableColumnsType<VoucherListItem> = hasPermission('push:view')
    ? [
        ...columns,
        {
          title: '操作',
          width: 110,
          fixed: 'right',
          render: (_, row) => (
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
        },
      ]
    : columns;

  return (
    <div>
      <PageHeader title="凭证查询" />
      <Form layout="inline" onFinish={handleSearch} style={{ marginBottom: 16, rowGap: 8 }}>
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
        <Form.Item>
          <Space>
            <Button type="primary" htmlType="submit">
              查询
            </Button>
            <Button onClick={() => setFilters({})}>重置</Button>
          </Space>
        </Form.Item>
      </Form>
      {error !== null ? (
        <ErrorState error={error} onRetry={() => refetch()} />
      ) : (
        <Table
          rowKey="id"
          loading={isLoading}
          columns={columnsWithActions}
          dataSource={data?.items ?? []}
          scroll={{ x: 'max-content' }}
          locale={{ emptyText: <EmptyState description="没有符合条件的凭证" /> }}
          onRow={(row) => ({ onClick: () => navigate(`/vouchers/${row.id}`) })}
          pagination={{
            current: pagination.page,
            pageSize: pagination.size,
            total: data?.total ?? 0,
            showSizeChanger: true,
            onChange: pagination.onChange,
          }}
        />
      )}
    </div>
  );
}
