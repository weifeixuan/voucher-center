import { Button, Drawer, Form, Input, Select, Space, Table, message } from 'antd';
import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import PageHeader from '@/shared/components/PageHeader';
import EmptyState from '@/shared/components/EmptyState';
import ErrorState from '@/shared/components/ErrorState';
import StatusTag from '@/shared/components/StatusTag';
import { usePagination } from '@/shared/hooks/usePagination';
import { usePermission } from '@/shared/hooks/usePermission';
import { createBook, getBookMetadata, listBooks, updateBook } from '@/features/config/api';
import type { Book, BookQuery, SaveBookInput } from '@/features/config/types';

interface FilterValues {
  bookCode?: string;
  bookName?: string;
  targetSystem?: string;
  status?: string;
}

export default function BooksPage() {
  const [filters, setFilters] = useState<FilterValues>({});
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Book | null>(null);
  const [form] = Form.useForm<SaveBookInput>();
  const pagination = usePagination();
  const queryClient = useQueryClient();
  const { hasPermission } = usePermission();
  const canManage = hasPermission('book:manage');
  const query: BookQuery = { ...filters, page: pagination.page, size: pagination.size };
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['books', query],
    queryFn: () => listBooks(query),
  });
  const { data: metadata } = useQuery({
    queryKey: ['book-options'],
    queryFn: getBookMetadata,
  });
  const targetSystems = (metadata?.targetSystems ?? []).map((item) => ({
    value: item.code,
    label: item.desc,
  }));
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['books'] });
  const save = useMutation({
    mutationFn: async (values: SaveBookInput) => {
      if (editing === null) {
        await createBook(values);
      } else {
        await updateBook(editing.id, values);
      }
    },
    onSuccess: async () => {
      message.success(editing === null ? '账套已创建' : '账套已更新');
      setOpen(false);
      setEditing(null);
      form.resetFields();
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });

  return (
    <div>
      <PageHeader
        title="账套管理"
        extra={
          canManage ? (
            <Button
              type="primary"
              onClick={() => {
                setEditing(null);
                form.resetFields();
                form.setFieldsValue({ targetSystem: 'MOCK', status: 'ENABLED' });
                setOpen(true);
              }}
            >
              新建账套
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
        <Form.Item name="bookCode" label="账套编码">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="bookName" label="账套名称">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="targetSystem" label="目标平台">
          <Select allowClear style={{ width: 140 }} options={targetSystems} />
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
        <Table<Book>
          rowKey="id"
          loading={isLoading}
          dataSource={data?.items ?? []}
          scroll={{ x: 'max-content' }}
          locale={{ emptyText: <EmptyState description="没有符合条件的账套" /> }}
          columns={[
            { title: '账套编码', dataIndex: 'bookCode', width: 160 },
            { title: '账套名称', dataIndex: 'bookName', width: 220, ellipsis: true },
            { title: '目标平台', dataIndex: 'targetSystemDesc', width: 120 },
            { title: '状态', width: 100, render: (_, row) => <StatusTag status={row.status} /> },
            {
              title: '操作',
              width: 90,
              fixed: 'right',
              render: (_, row) => (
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
      <Drawer
        title={editing === null ? '新建账套' : '编辑账套'}
        open={open}
        width={480}
        onClose={() => setOpen(false)}
        extra={
          <Space>
            <Button onClick={() => setOpen(false)}>取消</Button>
            <Button type="primary" loading={save.isPending} onClick={() => form.submit()}>
              保存
            </Button>
          </Space>
        }
      >
        <Form form={form} layout="vertical" onFinish={(values) => save.mutate(values)}>
          <Form.Item name="bookCode" label="账套编码" rules={[{ required: true }]}>
            <Input disabled={editing !== null} />
          </Form.Item>
          <Form.Item name="bookName" label="账套名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="targetSystem" label="目标平台" rules={[{ required: true }]}>
            <Select options={targetSystems} />
          </Form.Item>
          {editing !== null && (
            <Form.Item name="status" label="状态" rules={[{ required: true }]}>
              <Select
                options={[
                  { value: 'ENABLED', label: '启用' },
                  { value: 'DISABLED', label: '停用' },
                ]}
              />
            </Form.Item>
          )}
        </Form>
      </Drawer>
    </div>
  );
}
