import { Button, Form, Input, Select, Space, Table, type TableColumnsType } from 'antd';
import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import PageHeader from '@/shared/components/PageHeader';
import EmptyState from '@/shared/components/EmptyState';
import ErrorState from '@/shared/components/ErrorState';
import StatusTag from '@/shared/components/StatusTag';
import { usePagination } from '@/shared/hooks/usePagination';
import { formatDateTime } from '@/shared/utils/format';
import { getEventMetadata, listEvents } from '@/features/event/api';
import type { EventListItem, EventQuery } from '@/features/event/types';

interface FilterValues {
  sourceSystem?: string;
  status?: string;
  bookCode?: string;
  sourceEventNo?: string;
  bizModel?: string;
  eventType?: string;
  dateFrom?: string;
  dateTo?: string;
}

const columns: TableColumnsType<EventListItem> = [
  { title: '来源事件号', dataIndex: 'sourceEventNo', width: 200, ellipsis: true },
  { title: '来源系统', dataIndex: 'sourceSystem', width: 140 },
  {
    title: '业务模型',
    width: 160,
    render: (_, row) => `${row.bizModelDesc}（${row.bizModel}）`,
  },
  {
    title: '事件类型',
    width: 180,
    render: (_, row) => `${row.eventTypeDesc}（${row.eventType}）`,
  },
  { title: '账套', dataIndex: 'bookCode', width: 130 },
  { title: '业务日期', dataIndex: 'bizDate', width: 120 },
  { title: '状态', width: 110, render: (_, row) => <StatusTag status={row.status} /> },
  { title: '凭证号', dataIndex: 'voucherNo', width: 180, render: (value) => value || '-' },
  { title: '创建时间', dataIndex: 'createTime', width: 160, render: (value) => formatDateTime(value) },
];

export default function EventListPage() {
  const [filters, setFilters] = useState<FilterValues>({});
  const pagination = usePagination();
  const navigate = useNavigate();
  const query: EventQuery = { ...filters, page: pagination.page, size: pagination.size };
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['events', query],
    queryFn: () => listEvents(query),
  });
  const { data: metadata } = useQuery({
    queryKey: ['event-options'],
    queryFn: getEventMetadata,
  });
  const bizModelOptions = metadata?.bizModels.map((item) => ({
    value: item.code,
    label: item.desc,
  })) ?? [];
  const eventTypeOptions = metadata?.eventTypes.map((item) => ({
    value: item.code,
    label: item.desc,
  })) ?? [];

  const handleSearch = (values: FilterValues) => {
    setFilters(values);
    pagination.resetPage();
  };

  return (
    <div>
      <PageHeader title="事件查询" />
      <Form layout="inline" onFinish={handleSearch} style={{ marginBottom: 16, rowGap: 8 }}>
        <Form.Item name="sourceSystem" label="来源系统">
          <Input allowClear placeholder="loan-core" />
        </Form.Item>
        <Form.Item name="sourceEventNo" label="来源事件号">
          <Input allowClear placeholder="E20261206000001" />
        </Form.Item>
        <Form.Item name="status" label="状态">
          <Select
            allowClear
            style={{ width: 130 }}
            options={[
              { value: 'RECEIVED', label: '已接收' },
              { value: 'GENERATED', label: '已生成' },
              { value: 'NOT_MATCHED', label: '未匹配' },
              { value: 'FAILED', label: '失败' },
              { value: 'REVERSED', label: '已冲销' },
            ]}
          />
        </Form.Item>
        <Form.Item name="bizModel" label="业务模型">
          <Select
            allowClear
            style={{ width: 130 }}
            options={bizModelOptions}
          />
        </Form.Item>
        <Form.Item name="eventType" label="事件类型">
          <Select
            allowClear
            style={{ width: 140 }}
            options={eventTypeOptions}
          />
        </Form.Item>
        <Form.Item name="bookCode" label="账套">
          <Input allowClear placeholder="MOCK001" />
        </Form.Item>
        <Form.Item name="dateFrom" label="业务日期从">
          <Input type="date" />
        </Form.Item>
        <Form.Item name="dateTo" label="到">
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
          columns={columns}
          dataSource={data?.items ?? []}
          scroll={{ x: 'max-content' }}
          locale={{ emptyText: <EmptyState description="没有符合条件的事件" /> }}
          onRow={(row) => ({ onClick: () => navigate(`/events/${row.id}`) })}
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
