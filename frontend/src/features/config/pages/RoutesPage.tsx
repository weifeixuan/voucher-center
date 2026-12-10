import {
  Button,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  message,
} from 'antd';
import { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import PageHeader from '@/shared/components/PageHeader';
import EmptyState from '@/shared/components/EmptyState';
import ErrorState from '@/shared/components/ErrorState';
import { usePagination } from '@/shared/hooks/usePagination';
import { usePermission } from '@/shared/hooks/usePermission';
import {
  createRoute,
  deleteRoute,
  getBookMetadata,
  listAccounts,
  listRoutes,
  updateRoute,
} from '@/features/config/api';
import type { AccountRoute, RouteQuery, SaveRouteInput } from '@/features/config/types';

interface FilterValues {
  routeDimCode?: string;
  dimValueCode?: string;
  accountCode?: string;
}

export default function RoutesPage() {
  const [bookId, setBookId] = useState<number | undefined>();
  const [filters, setFilters] = useState<FilterValues>({});
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<AccountRoute | null>(null);
  const [form] = Form.useForm<SaveRouteInput>();
  const pagination = usePagination();
  const queryClient = useQueryClient();
  const { hasPermission } = usePermission();
  const canManage = hasPermission('account:manage');
  const { data: metadata } = useQuery({
    queryKey: ['book-options'],
    queryFn: getBookMetadata,
  });
  const { data: accounts } = useQuery({
    queryKey: ['accounts', 'options', bookId],
    queryFn: () => {
      if (bookId === undefined) {
        return Promise.reject(new Error('请选择账套'));
      }
      return listAccounts({ bookId, page: 1, size: 100 });
    },
    enabled: bookId !== undefined,
  });
  useEffect(() => {
    if (bookId === undefined && metadata?.books.length) {
      setBookId(metadata.books[0].id);
    }
  }, [bookId, metadata]);
  const query: RouteQuery | null =
    bookId === undefined ? null : { bookId, ...filters, page: pagination.page, size: pagination.size };
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['routes', query],
    queryFn: () => {
      if (query === null) {
        return Promise.reject(new Error('请选择账套'));
      }
      return listRoutes(query);
    },
    enabled: query !== null,
  });
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['routes'] });
  const save = useMutation({
    mutationFn: (values: SaveRouteInput) =>
      bookId === undefined
        ? Promise.reject(new Error('请选择账套'))
        : editing === null
          ? createRoute(bookId, values)
          : updateRoute(bookId, editing.id, values),
    onSuccess: async () => {
      message.success(editing === null ? '路由已创建' : '路由已更新');
      setOpen(false);
      setEditing(null);
      form.resetFields();
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const remove = useMutation({
    mutationFn: (routeId: number) =>
      bookId === undefined
        ? Promise.reject(new Error('请选择账套'))
        : deleteRoute(bookId, routeId),
    onSuccess: async () => {
      message.success('路由已删除');
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const bookOptions = (metadata?.books ?? []).map((book) => ({
    value: book.id,
    label: `${book.bookCode} · ${book.bookName}`,
  }));
  const accountOptions = (accounts?.items ?? []).map((account) => ({
    value: account.accountCode,
    label: `${account.accountCode} · ${account.accountName}`,
  }));

  return (
    <div>
      <PageHeader
        title="科目路由"
        extra={
          canManage ? (
            <Button
              type="primary"
              onClick={() => {
                setEditing(null);
                form.resetFields();
                setOpen(true);
              }}
            >
              新建路由
            </Button>
          ) : undefined
        }
      />
      <Space style={{ marginBottom: 16 }} wrap>
        <span>账套：</span>
        <Select
          style={{ width: 240 }}
          value={bookId}
          options={bookOptions}
          onChange={(value) => {
            setBookId(value);
            pagination.resetPage();
          }}
        />
      </Space>
      <Form
        layout="inline"
        onFinish={(values: FilterValues) => {
          setFilters(values);
          pagination.resetPage();
        }}
        style={{ marginBottom: 16, rowGap: 8 }}
      >
        <Form.Item name="routeDimCode" label="路由维度">
          <Input allowClear placeholder="PRODUCT" />
        </Form.Item>
        <Form.Item name="dimValueCode" label="维度值编码">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="accountCode" label="科目编码">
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
        <Table<AccountRoute>
          rowKey="id"
          loading={isLoading}
          dataSource={data?.items ?? []}
          scroll={{ x: 'max-content' }}
          locale={{ emptyText: <EmptyState description="没有符合条件的科目路由" /> }}
          columns={[
            { title: '路由维度', dataIndex: 'routeDimCode', width: 140 },
            { title: '维度值编码', dataIndex: 'dimValueCode', width: 180 },
            { title: '科目编码', dataIndex: 'accountCode', width: 160 },
            {
              title: '操作',
              width: 160,
              fixed: 'right',
              render: (_, row) => (
                <Space>
                  <Button
                    size="small"
                    disabled={!canManage}
                    onClick={() => {
                      setEditing(row);
                      form.setFieldsValue(row);
                      setOpen(true);
                    }}
                  >
                    编辑
                  </Button>
                  <Popconfirm
                    title="确认删除路由？"
                    onConfirm={() => remove.mutate(row.id)}
                  >
                    <Button size="small" danger disabled={!canManage}>
                      删除
                    </Button>
                  </Popconfirm>
                </Space>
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
        title={editing === null ? '新建路由' : '编辑路由'}
        open={open}
        onCancel={() => setOpen(false)}
        onOk={() => form.submit()}
        confirmLoading={save.isPending}
      >
        <Form form={form} layout="vertical" onFinish={(values) => save.mutate(values)}>
          <Form.Item name="routeDimCode" label="路由维度" rules={[{ required: true }]}>
            <Input placeholder="PRODUCT" />
          </Form.Item>
          <Form.Item name="dimValueCode" label="维度值编码" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="accountCode" label="科目编码" rules={[{ required: true }]}>
            <Select
              showSearch
              optionFilterProp="label"
              options={accountOptions}
              placeholder="从当前账套科目清单选择"
            />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
