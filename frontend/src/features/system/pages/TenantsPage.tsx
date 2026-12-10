import { Button, Form, Input, Modal, Popconfirm, Select, Space, Table, message } from 'antd';
import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import PageHeader from '@/shared/components/PageHeader';
import EmptyState from '@/shared/components/EmptyState';
import ErrorState from '@/shared/components/ErrorState';
import StatusTag from '@/shared/components/StatusTag';
import { usePagination } from '@/shared/hooks/usePagination';
import { usePermission } from '@/shared/hooks/usePermission';
import {
  createTenant,
  listTenants,
  updateTenantStatus,
} from '@/features/system/api';
import type { CreateTenantInput, Tenant, TenantQuery } from '@/features/system/types';

interface FilterValues {
  tenantCode?: string;
  tenantName?: string;
  status?: string;
}

export default function TenantsPage() {
  const [filters, setFilters] = useState<FilterValues>({});
  const [open, setOpen] = useState(false);
  const [form] = Form.useForm<CreateTenantInput>();
  const pagination = usePagination();
  const queryClient = useQueryClient();
  const { hasPermission } = usePermission();
  const canManage = hasPermission('platform:tenant:manage');
  const query: TenantQuery = { ...filters, page: pagination.page, size: pagination.size };
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['tenants', query],
    queryFn: () => listTenants(query),
  });
  const create = useMutation({
    mutationFn: createTenant,
    onSuccess: async () => {
      message.success('租户已开通');
      setOpen(false);
      form.resetFields();
      await queryClient.invalidateQueries({ queryKey: ['tenants'] });
    },
    onError: (caught) => message.error(caught.message),
  });
  const status = useMutation({
    mutationFn: ({ id, next }: { id: number; next: string }) => updateTenantStatus(id, next),
    onSuccess: async () => {
      message.success('租户状态已更新');
      await queryClient.invalidateQueries({ queryKey: ['tenants'] });
    },
    onError: (caught) => message.error(caught.message),
  });

  return (
    <div>
      <PageHeader
        title="租户管理"
        extra={
          canManage ? (
            <Button type="primary" onClick={() => setOpen(true)}>
              开通租户
            </Button>
          ) : undefined
        }
      />
      <Form
        layout="inline"
        onFinish={(values: FilterValues) => {
          setFilters(values);
          pagination.resetPage();
        }}
        style={{ marginBottom: 16, rowGap: 8 }}
      >
        <Form.Item name="tenantCode" label="租户编码">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="tenantName" label="租户名称">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="status" label="状态">
          <Select
            allowClear
            style={{ width: 120 }}
            options={[
              { value: 'ENABLED', label: '启用' },
              { value: 'DISABLED', label: '停用' },
            ]}
          />
        </Form.Item>
        <Form.Item>
          <Space>
            <Button type="primary" htmlType="submit">
              查询
            </Button>
            <Button
              onClick={() => {
                setFilters({});
                pagination.resetPage();
              }}
            >
              重置
            </Button>
          </Space>
        </Form.Item>
      </Form>
      {error !== null ? (
        <ErrorState error={error} onRetry={() => refetch()} />
      ) : (
        <Table<Tenant>
          rowKey="id"
          loading={isLoading}
          dataSource={data?.items ?? []}
          scroll={{ x: 'max-content' }}
          locale={{ emptyText: <EmptyState description="没有符合条件的租户" /> }}
          columns={[
            { title: '租户编码', dataIndex: 'tenantCode', width: 160 },
            { title: '租户名称', dataIndex: 'tenantName', width: 220, ellipsis: true },
            { title: '状态', width: 100, render: (_, row) => <StatusTag status={row.status} /> },
            { title: '创建时间', dataIndex: 'createTime', width: 180 },
            {
              title: '操作',
              width: 130,
              fixed: 'right',
              render: (_, row) => (
                <Popconfirm
                  title={row.status === 'ENABLED' ? '确认停用租户？' : '确认启用租户？'}
                  onConfirm={() =>
                    status.mutate({
                      id: row.id,
                      next: row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED',
                    })
                  }
                >
                  <Button size="small" disabled={!canManage}>
                    {row.status === 'ENABLED' ? '停用' : '启用'}
                  </Button>
                </Popconfirm>
              ),
            },
          ]}
          pagination={{
            current: pagination.page,
            pageSize: pagination.size,
            total: data?.total ?? 0,
            showSizeChanger: true,
            onChange: pagination.onChange,
          }}
        />
      )}
      <Modal
        title="开通租户"
        open={open}
        onCancel={() => setOpen(false)}
        onOk={() => form.submit()}
        confirmLoading={create.isPending}
        destroyOnHidden
      >
        <Form form={form} layout="vertical" onFinish={(values) => create.mutate(values)}>
          <Form.Item name="tenantCode" label="租户编码" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="tenantName" label="租户名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="adminUsername" label="管理员用户名" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="adminRealName" label="管理员姓名" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="adminPassword" label="初始密码" rules={[{ required: true }]}>
            <Input.Password />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
