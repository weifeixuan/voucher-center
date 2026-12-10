import {
  Button,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Tag,
  message,
} from 'antd';
import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import PageHeader from '@/shared/components/PageHeader';
import ErrorState from '@/shared/components/ErrorState';
import FilterBar from '@/shared/components/FilterBar';
import DataTable from '@/shared/components/DataTable';
import { actionsColumn, statusColumn, textColumn } from '@/shared/components/columns';
import { useListState } from '@/shared/hooks/useListState';
import { usePermission } from '@/shared/hooks/usePermission';
import {
  createUser,
  listRoles,
  listUsers,
  replaceUserRoles,
  resetUserPassword,
  updateUserStatus,
} from '@/features/system/api';
import type { CreateUserInput, User, UserQuery } from '@/features/system/types';

interface FilterValues {
  username?: string;
  realName?: string;
  status?: string;
}

interface ResetValues {
  password: string;
}

interface RoleValues {
  roleIds: number[];
}

export default function UsersPage() {
  const list = useListState<FilterValues>();
  const [createOpen, setCreateOpen] = useState(false);
  const [resetUser, setResetUser] = useState<User | null>(null);
  const [rolesUser, setRolesUser] = useState<User | null>(null);
  const [createForm] = Form.useForm<CreateUserInput>();
  const [resetForm] = Form.useForm<ResetValues>();
  const [rolesForm] = Form.useForm<RoleValues>();
  const queryClient = useQueryClient();
  const { hasPermission } = usePermission();
  const canManage = hasPermission('system:user:manage');
  const query: UserQuery = list.query;
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['users', query],
    queryFn: () => listUsers(query),
  });
  const { data: roles } = useQuery({
    queryKey: ['roles', 'options'],
    queryFn: () => listRoles({ page: 1, size: 100 }),
  });
  const roleOptions = (roles?.items ?? []).map((role) => ({
    value: role.id,
    label: role.roleName,
  }));
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['users'] });
  const create = useMutation({
    mutationFn: createUser,
    onSuccess: async () => {
      message.success('用户已创建');
      setCreateOpen(false);
      createForm.resetFields();
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const status = useMutation({
    mutationFn: ({ id, next }: { id: number; next: string }) => updateUserStatus(id, next),
    onSuccess: async () => {
      message.success('用户状态已更新');
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const reset = useMutation({
    mutationFn: ({ id, password }: { id: number; password: string }) =>
      resetUserPassword(id, password),
    onSuccess: async () => {
      message.success('密码已重置');
      setResetUser(null);
      resetForm.resetFields();
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const replaceRoles = useMutation({
    mutationFn: ({ id, roleIds }: { id: number; roleIds: number[] }) =>
      replaceUserRoles(id, roleIds),
    onSuccess: async () => {
      message.success('用户角色已更新');
      setRolesUser(null);
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });

  return (
    <div>
      <PageHeader
        title="用户管理"
        extra={
          canManage ? (
            <Button type="primary" onClick={() => setCreateOpen(true)}>
              新建用户
            </Button>
          ) : undefined
        }
      />
      <FilterBar<FilterValues> onSearch={list.search} onReset={list.reset}>
        <Form.Item name="username" label="用户名">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="realName" label="姓名">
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
      </FilterBar>
      {error !== null ? (
        <ErrorState error={error} onRetry={() => refetch()} />
      ) : (
        <DataTable<User>
          rowKey="id"
          loading={isLoading}
          dataSource={data?.items ?? []}
          tableLayout="fixed"
          scroll={false}
          emptyText="没有符合条件的用户"
          columns={[
            textColumn<User>({ title: '用户名', dataIndex: 'username', width: 140 }),
            textColumn<User>({ title: '姓名', dataIndex: 'realName', width: 120 }),
            {
              title: '角色',
              width: 220,
              render: (_, row) =>
                row.roles.length === 0
                  ? '-'
                  : row.roles.map((role) => <Tag key={role.id}>{role.roleName}</Tag>),
            },
            statusColumn<User>({ title: '状态', width: 90, value: (row) => row.status }),
            {
              title: '需改密',
              width: 90,
              render: (_, row) => (row.mustChangePassword ? '是' : '否'),
            },
            actionsColumn<User>({
              width: 240,
              fixed: false,
              render: (row) => (
                <Space>
                  <Button
                    size="small"
                    disabled={!canManage}
                    onClick={() => {
                      setRolesUser(row);
                      rolesForm.setFieldsValue({ roleIds: row.roles.map((role) => role.id) });
                    }}
                  >
                    编辑角色
                  </Button>
                  <Button
                    size="small"
                    disabled={!canManage}
                    onClick={() => {
                      setResetUser(row);
                      resetForm.resetFields();
                    }}
                  >
                    重置密码
                  </Button>
                  <Popconfirm
                    title={row.status === 'ENABLED' ? '确认停用用户？' : '确认启用用户？'}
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
                </Space>
              ),
            }),
          ]}
          pagination={list.pagination(data?.total ?? 0)}
        />
      )}

      <Modal
        title="新建用户"
        open={createOpen}
        onCancel={() => setCreateOpen(false)}
        onOk={() => createForm.submit()}
        confirmLoading={create.isPending}
      >
        <Form form={createForm} layout="vertical" onFinish={(values) => create.mutate(values)}>
          <Form.Item name="username" label="用户名" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="realName" label="姓名" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="password" label="初始密码" rules={[{ required: true }]}>
            <Input.Password />
          </Form.Item>
          <Form.Item name="roleIds" label="角色" rules={[{ required: true }]}>
            <Select mode="multiple" options={roleOptions} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`重置密码 · ${resetUser?.username ?? ''}`}
        open={resetUser !== null}
        onCancel={() => setResetUser(null)}
        onOk={() => resetForm.submit()}
        confirmLoading={reset.isPending}
      >
        <Form
          form={resetForm}
          layout="vertical"
          onFinish={(values) => {
            if (resetUser !== null) {
              reset.mutate({ id: resetUser.id, password: values.password });
            }
          }}
        >
          <Form.Item name="password" label="临时密码" rules={[{ required: true }]}>
            <Input.Password />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`编辑角色 · ${rolesUser?.username ?? ''}`}
        open={rolesUser !== null}
        onCancel={() => setRolesUser(null)}
        onOk={() => rolesForm.submit()}
        confirmLoading={replaceRoles.isPending}
      >
        <Form
          form={rolesForm}
          layout="vertical"
          onFinish={(values) => {
            if (rolesUser !== null) {
              replaceRoles.mutate({ id: rolesUser.id, roleIds: values.roleIds });
            }
          }}
        >
          <Form.Item name="roleIds" label="角色" rules={[{ required: true }]}>
            <Select mode="multiple" options={roleOptions} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
