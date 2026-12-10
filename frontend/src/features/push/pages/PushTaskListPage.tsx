import {
  Button,
  Form,
  Input,
  Modal,
  Select,
  Space,
  Table,
  message,
  type TableColumnsType,
} from 'antd';
import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import PageHeader from '@/shared/components/PageHeader';
import EmptyState from '@/shared/components/EmptyState';
import ErrorState from '@/shared/components/ErrorState';
import { usePagination } from '@/shared/hooks/usePagination';
import StatusTag from '@/shared/components/StatusTag';
import { useAuth } from '@/shared/auth/auth';
import { listPushTasks, retryPushTask } from '@/features/push/api';
import type { PushTask, PushTaskQuery } from '@/features/push/types';
import { formatDateTime } from '@/shared/utils/format';

interface FilterValues {
  status?: string;
  bookCode?: string;
  voucherNo?: string;
}

export default function PushTaskListPage() {
  const [searchParams] = useSearchParams();
  const location = useLocation();
  const [filters, setFilters] = useState<FilterValues>(() => ({
    voucherNo: searchParams.get('voucherNo') ?? undefined,
  }));
  const pagination = usePagination();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { hasPermission } = useAuth();
  const query: PushTaskQuery = { ...filters, page: pagination.page, size: pagination.size };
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
    { title: '凭证号', dataIndex: 'voucherNo', width: 180 },
    { title: '账套', dataIndex: 'bookCode', width: 130 },
    { title: '状态', width: 100, render: (_, row) => <StatusTag status={row.status} /> },
    { title: '尝试次数', dataIndex: 'attemptCount', width: 90 },
    {
      title: '下次重试',
      dataIndex: 'nextRetryTime',
      width: 160,
      render: (value) => formatDateTime(value),
    },
    {
      title: '外部凭证号',
      dataIndex: 'extVoucherNo',
      width: 180,
      render: (value) => value ?? '-',
    },
    {
      title: '失败原因',
      dataIndex: 'errorMsg',
      width: 220,
      ellipsis: true,
      render: (value) => value ?? '-',
    },
    {
      title: '最近尝试时间',
      dataIndex: 'lastAttemptTime',
      width: 160,
      render: (value) => formatDateTime(value),
    },
    {
      title: '推送成功时间',
      dataIndex: 'pushTime',
      width: 160,
      render: (value) => formatDateTime(value),
    },
    {
      title: '操作',
      width: 160,
      fixed: 'right',
      render: (_, row) => (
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
    },
  ];

  return (
    <div>
      <PageHeader title="推送监控" />
      <Form layout="inline" onFinish={(values) => {
        setFilters(values);
        pagination.resetPage();
      }} style={{ marginBottom: 16 }}>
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
          locale={{ emptyText: <EmptyState description="没有符合条件的推送任务" /> }}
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
