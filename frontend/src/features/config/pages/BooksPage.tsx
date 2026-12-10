import { Button, Drawer, Form, Input, Select, Space, message } from 'antd';
import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import PageHeader from '@/shared/components/PageHeader';
import ErrorState from '@/shared/components/ErrorState';
import FilterBar from '@/shared/components/FilterBar';
import DataTable from '@/shared/components/DataTable';
import { actionsColumn, statusColumn, textColumn } from '@/shared/components/columns';
import { useListState } from '@/shared/hooks/useListState';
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
  const list = useListState<FilterValues>();
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Book | null>(null);
  const [form] = Form.useForm<SaveBookInput>();
  const queryClient = useQueryClient();
  const { hasPermission } = usePermission();
  const canManage = hasPermission('book:manage');
  const query: BookQuery = list.query;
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
      <FilterBar<FilterValues> onSearch={list.search} onReset={list.reset}>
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
      </FilterBar>
      {error !== null ? (
        <ErrorState error={error} onRetry={() => refetch()} />
      ) : (
        <DataTable<Book>
          rowKey="id"
          loading={isLoading}
          dataSource={data?.items ?? []}
          emptyText="没有符合条件的账套"
          columns={[
            textColumn<Book>({ title: '账套编码', dataIndex: 'bookCode', width: 160 }),
            textColumn<Book>({
              title: '账套名称',
              dataIndex: 'bookName',
              width: 220,
              ellipsis: true,
            }),
            textColumn<Book>({ title: '目标平台', dataIndex: 'targetSystemDesc', width: 120 }),
            statusColumn<Book>({ title: '状态', width: 100, value: (row) => row.status }),
            actionsColumn<Book>({
              width: 90,
              render: (row) => (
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
            }),
          ]}
          pagination={list.pagination(data?.total ?? 0)}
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
