import { Button, Checkbox, Form, Input, Modal, Space, Table, Tag, message } from 'antd';
import { useMemo, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import PageHeader from '@/shared/components/PageHeader';
import EmptyState from '@/shared/components/EmptyState';
import ErrorState from '@/shared/components/ErrorState';
import { usePagination } from '@/shared/hooks/usePagination';
import { usePermission } from '@/shared/hooks/usePermission';
import {
  createRole,
  listRoles,
  replaceRolePermissions,
} from '@/features/system/api';
import { PERMISSION_OPTIONS } from '@/features/system/permissions';
import type { CreateRoleInput, Role, RoleQuery } from '@/features/system/types';

interface FilterValues {
  roleCode?: string;
  roleName?: string;
}

export default function RolesPage() {
  const [filters, setFilters] = useState<FilterValues>({});
  const [createOpen, setCreateOpen] = useState(false);
  const [permissionRole, setPermissionRole] = useState<Role | null>(null);
  const [selectedPermissions, setSelectedPermissions] = useState<string[]>([]);
  const [form] = Form.useForm<CreateRoleInput>();
  const pagination = usePagination();
  const queryClient = useQueryClient();
  const { hasPermission } = usePermission();
  const canManage = hasPermission('system:role:manage');
  const query: RoleQuery = { ...filters, page: pagination.page, size: pagination.size };
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['roles', query],
    queryFn: () => listRoles(query),
  });
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['roles'] });
  const create = useMutation({
    mutationFn: createRole,
    onSuccess: async () => {
      message.success('角色已创建');
      setCreateOpen(false);
      form.resetFields();
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const savePermissions = useMutation({
    mutationFn: ({ id, permissions }: { id: number; permissions: string[] }) =>
      replaceRolePermissions(id, permissions),
    onSuccess: async () => {
      message.success('角色权限已保存');
      setPermissionRole(null);
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const groups = useMemo(() => {
    const map = new Map<string, typeof PERMISSION_OPTIONS>();
    PERMISSION_OPTIONS.forEach((item) => {
      map.set(item.group, [...(map.get(item.group) ?? []), item]);
    });
    return [...map.entries()];
  }, []);

  return (
    <div>
      <PageHeader
        title="角色管理"
        extra={
          canManage ? (
            <Button type="primary" onClick={() => setCreateOpen(true)}>
              新建角色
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
        <Form.Item name="roleCode" label="角色编码">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="roleName" label="角色名称">
          <Input allowClear />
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
        <Table<Role>
          rowKey="id"
          loading={isLoading}
          dataSource={data?.items ?? []}
          scroll={{ x: 'max-content' }}
          locale={{ emptyText: <EmptyState description="没有符合条件的角色" /> }}
          columns={[
            { title: '角色编码', dataIndex: 'roleCode', width: 180 },
            { title: '角色名称', dataIndex: 'roleName', width: 180, ellipsis: true },
            {
              title: '内置',
              width: 90,
              render: (_, row) => (row.builtIn ? <Tag color="blue">是</Tag> : '否'),
            },
            { title: '权限数', width: 90, render: (_, row) => row.permissions.length },
            {
              title: '操作',
              width: 130,
              fixed: 'right',
              render: (_, row) => (
                <Button
                  size="small"
                  disabled={!canManage || row.builtIn}
                  onClick={() => {
                    setPermissionRole(row);
                    setSelectedPermissions(row.permissions);
                  }}
                >
                  编辑权限
                </Button>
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
        title="新建角色"
        open={createOpen}
        onCancel={() => setCreateOpen(false)}
        onOk={() => form.submit()}
        confirmLoading={create.isPending}
      >
        <Form form={form} layout="vertical" onFinish={(values) => create.mutate(values)}>
          <Form.Item name="roleCode" label="角色编码" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="roleName" label="角色名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`编辑权限 · ${permissionRole?.roleName ?? ''}`}
        open={permissionRole !== null}
        width={720}
        onCancel={() => setPermissionRole(null)}
        onOk={() => {
          if (permissionRole !== null) {
            savePermissions.mutate({
              id: permissionRole.id,
              permissions: selectedPermissions,
            });
          }
        }}
        confirmLoading={savePermissions.isPending}
      >
        <Checkbox.Group
          value={selectedPermissions}
          onChange={(values) => setSelectedPermissions(values as string[])}
          style={{ width: '100%' }}
        >
          {groups.map(([group, options]) => (
            <div key={group} style={{ marginBottom: 18 }}>
              <div style={{ fontWeight: 600, marginBottom: 10 }}>{group}</div>
              <Space direction="vertical">
                {options.map((option) => (
                  <Checkbox key={option.code} value={option.code}>
                    {option.label}（{option.code}）
                  </Checkbox>
                ))}
              </Space>
            </div>
          ))}
        </Checkbox.Group>
      </Modal>
    </div>
  );
}
