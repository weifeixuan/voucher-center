import { Form, Input, Select, type TableColumnsType } from 'antd';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import PageHeader from '@/shared/components/PageHeader';
import ErrorState from '@/shared/components/ErrorState';
import FilterBar from '@/shared/components/FilterBar';
import DataTable from '@/shared/components/DataTable';
import { dateTimeColumn, statusColumn, textColumn } from '@/shared/components/columns';
import { useListState } from '@/shared/hooks/useListState';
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
  textColumn<EventListItem>({
    title: '来源事件号',
    dataIndex: 'sourceEventNo',
    width: 200,
    ellipsis: true,
  }),
  textColumn<EventListItem>({ title: '来源系统', dataIndex: 'sourceSystem', width: 140 }),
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
  textColumn<EventListItem>({ title: '账套', dataIndex: 'bookCode', width: 130 }),
  textColumn<EventListItem>({ title: '业务日期', dataIndex: 'bizDate', width: 120 }),
  statusColumn<EventListItem>({ title: '状态', width: 110, value: (row) => row.status }),
  textColumn<EventListItem>({ title: '凭证号', dataIndex: 'voucherNo', width: 180 }),
  dateTimeColumn<EventListItem>({
    title: '创建时间',
    width: 160,
    value: (row) => row.createTime,
  }),
];

export default function EventListPage() {
  const list = useListState<FilterValues>();
  const navigate = useNavigate();
  const query: EventQuery = list.query;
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

  return (
    <div>
      <PageHeader title="事件查询" />
      <FilterBar<FilterValues> onSearch={list.search} onReset={list.reset}>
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
      </FilterBar>
      {error !== null ? (
        <ErrorState error={error} onRetry={() => refetch()} />
      ) : (
        <DataTable
          rowKey="id"
          loading={isLoading}
          columns={columns}
          dataSource={data?.items ?? []}
          emptyText="没有符合条件的事件"
          onRow={(row) => ({ onClick: () => navigate(`/events/${row.id}`) })}
          pagination={list.pagination(data?.total ?? 0)}
        />
      )}
    </div>
  );
}
