import {
  Button,
  Form,
  Input,
  Modal,
  Select,
  Space,
  message,
  type TableColumnsType,
} from 'antd';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import PageHeader from '@/shared/components/PageHeader';
import ErrorState from '@/shared/components/ErrorState';
import FilterBar from '@/shared/components/FilterBar';
import DataTable from '@/shared/components/DataTable';
import {
  actionsColumn,
  dateTimeColumn,
  statusColumn,
  textColumn,
} from '@/shared/components/columns';
import { useListState } from '@/shared/hooks/useListState';
import { usePermission } from '@/shared/hooks/usePermission';
import { listPushTasks, retryPushTask } from '@/features/push/api';
import type { PushTask, PushTaskQuery } from '@/features/push/types';

interface FilterValues {
  status?: string;
  bookCode?: string;
  voucherNo?: string;
}

export default function PushTaskListPage() {
  const [searchParams] = useSearchParams();
  const location = useLocation();
  const list = useListState<FilterValues>({
    voucherNo: searchParams.get('voucherNo') ?? undefined,
  });
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { hasPermission } = usePermission();
  const query: PushTaskQuery = list.query;
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['push-tasks', query],
    queryFn: () => listPushTasks(query),
  });
  const retry = useMutation({
    mutationFn: retryPushTask,
    onSuccess: async () => {
      message.success('已重新排队');
      await queryClient.invalidateQueries({ queryKey: ['push-tasks'] });
    },
    onError: (caught) => message.error(caught.message),
  });
  const handleRetry = (id: number) => {
    Modal.confirm({
      title: '确认重试推送任务',
      content: '任务会重置为待推送，等待调度器再次执行。',
      okText: '确认重试',
      cancelText: '取消',
      onOk: () => retry.mutate(id),
    });
  };

  const columns: TableColumnsType<PushTask> = [
    textColumn<PushTask>({ title: '凭证号', dataIndex: 'voucherNo', width: 180 }),
    textColumn<PushTask>({ title: '账套', dataIndex: 'bookCode', width: 130 }),
    statusColumn<PushTask>({ title: '状态', width: 100, value: (row) => row.status }),
    textColumn<PushTask>({ title: '尝试次数', dataIndex: 'attemptCount', width: 90 }),
    dateTimeColumn<PushTask>({
      title: '下次重试',
      width: 160,
      value: (row) => row.nextRetryTime,
    }),
    textColumn<PushTask>({ title: '外部凭证号', dataIndex: 'extVoucherNo', width: 180 }),
    textColumn<PushTask>({
      title: '失败原因',
      dataIndex: 'errorMsg',
      width: 220,
      ellipsis: true,
    }),
    dateTimeColumn<PushTask>({
      title: '最近尝试时间',
      width: 160,
      value: (row) => row.lastAttemptTime,
    }),
    dateTimeColumn<PushTask>({
      title: '推送成功时间',
      width: 160,
      value: (row) => row.pushTime,
    }),
    actionsColumn<PushTask>({
      width: 160,
      render: (row) => (
        <Space>
          {hasPermission('voucher:view') && (
            <Button size="small" onClick={() => navigate(`/vouchers/${row.voucherId}`, {
              state: { from: `/push-tasks${location.search}` },
            })}>
              凭证
            </Button>
          )}
          {hasPermission('push:retry') && (
            <Button
              size="small"
              danger
              disabled={row.status !== 'FAILED'}
              loading={retry.isPending}
              onClick={() => handleRetry(row.id)}
            >
              重试
            </Button>
          )}
        </Space>
      ),
    }),
  ];

  return (
    <div>
      <PageHeader title="推送监控" />
      <FilterBar<FilterValues> onSearch={list.search} onReset={list.reset}>
        <Form.Item name="status" label="状态">
          <Select
            allowClear
            style={{ width: 140 }}
            options={[
              { value: 'PENDING', label: '待推送' },
              { value: 'PUSHING', label: '推送中' },
              { value: 'SUCCESS', label: '成功' },
              { value: 'FAILED', label: '失败' },
              { value: 'CANCELED', label: '已取消' },
            ]}
          />
        </Form.Item>
        <Form.Item name="bookCode" label="账套">
          <Input allowClear placeholder="MOCK001" />
        </Form.Item>
        <Form.Item name="voucherNo" label="凭证号">
          <Input allowClear />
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
          emptyText="没有符合条件的推送任务"
          pagination={list.pagination(data?.total ?? 0)}
        />
      )}
    </div>
  );
}
