import {
  Button,
  Drawer,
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
  createAccount,
  deleteAccount,
  getBookMetadata,
  importAccounts,
  listAccounts,
  updateAccount,
} from '@/features/config/api';
import type { Account, AccountQuery, SaveAccountInput } from '@/features/config/types';

interface FilterValues {
  accountCode?: string;
  accountName?: string;
}

export default function AccountsPage() {
  const [bookId, setBookId] = useState<number | undefined>();
  const [filters, setFilters] = useState<FilterValues>({});
  const [open, setOpen] = useState(false);
  const [importOpen, setImportOpen] = useState(false);
  const [editing, setEditing] = useState<Account | null>(null);
  const [form] = Form.useForm<SaveAccountInput>();
  const [importForm] = Form.useForm<{ accounts: string }>();
  const pagination = usePagination();
  const queryClient = useQueryClient();
  const { hasPermission } = usePermission();
  const canManage = hasPermission('account:manage');
  const { data: metadata } = useQuery({
    queryKey: ['book-options'],
    queryFn: getBookMetadata,
  });
  useEffect(() => {
    if (bookId === undefined && metadata?.books.length) {
      setBookId(metadata.books[0].id);
    }
  }, [bookId, metadata]);
  const query: AccountQuery | null =
    bookId === undefined ? null : { bookId, ...filters, page: pagination.page, size: pagination.size };
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['accounts', query],
    queryFn: () => {
      if (query === null) {
        return Promise.reject(new Error('请选择账套'));
      }
      return listAccounts(query);
    },
    enabled: query !== null,
  });
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['accounts'] });
  const save = useMutation({
    mutationFn: (values: SaveAccountInput) =>
      bookId === undefined
        ? Promise.reject(new Error('请选择账套'))
        : editing === null
          ? createAccount(bookId, values)
          : updateAccount(bookId, editing.id, values),
    onSuccess: async () => {
      message.success(editing === null ? '科目已创建' : '科目已更新');
      setOpen(false);
      setEditing(null);
      form.resetFields();
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const remove = useMutation({
    mutationFn: (accountId: number) =>
      bookId === undefined
        ? Promise.reject(new Error('请选择账套'))
        : deleteAccount(bookId, accountId),
    onSuccess: async () => {
      message.success('科目已删除');
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const importMutation = useMutation({
    mutationFn: (values: { accounts: string }) => {
      if (bookId === undefined) {
        return Promise.reject(new Error('请选择账套'));
      }
      const accounts = JSON.parse(values.accounts) as SaveAccountInput[];
      return importAccounts(bookId, accounts);
    },
    onSuccess: async () => {
      message.success('科目已批量导入');
      setImportOpen(false);
      importForm.resetFields();
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });
  const bookOptions = (metadata?.books ?? []).map((book) => ({
    value: book.id,
    label: `${book.bookCode} · ${book.bookName}`,
  }));

  return (
    <div>
      <PageHeader
        title="科目清单"
        extra={
          canManage ? (
            <Space>
              <Button onClick={() => setImportOpen(true)}>批量导入</Button>
              <Button
                type="primary"
                onClick={() => {
                  setEditing(null);
                  form.resetFields();
                  setOpen(true);
                }}
              >
                新建科目
              </Button>
            </Space>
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
        <Form.Item name="accountCode" label="科目编码">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="accountName" label="科目名称">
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
        <Table<Account>
          rowKey="id"
          loading={isLoading}
          dataSource={data?.items ?? []}
          scroll={{ x: 'max-content' }}
          locale={{ emptyText: <EmptyState description="没有符合条件的科目" /> }}
          columns={[
            { title: '科目编码', dataIndex: 'accountCode', width: 160 },
            { title: '科目名称', dataIndex: 'accountName', width: 220, ellipsis: true },
            {
              title: '上级科目',
              dataIndex: 'parentCode',
              width: 160,
              render: (value) => value ?? '-',
            },
            {
              title: '辅助核算',
              dataIndex: 'assistRequired',
              width: 200,
              ellipsis: true,
              render: (value) => value ?? '-',
            },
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
                    title="确认删除科目？"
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
      <Drawer
        title={editing === null ? '新建科目' : '编辑科目'}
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
          <Form.Item name="accountCode" label="科目编码" rules={[{ required: true }]}>
            <Input disabled={editing !== null} />
          </Form.Item>
          <Form.Item name="accountName" label="科目名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="parentCode" label="上级科目">
            <Input />
          </Form.Item>
          <Form.Item name="assistRequired" label="辅助核算要求">
            <Input placeholder="如 CUSTOMER,PRODUCT" />
          </Form.Item>
        </Form>
      </Drawer>
      <Modal
        title="批量导入科目"
        open={importOpen}
        onCancel={() => setImportOpen(false)}
        onOk={() => importForm.submit()}
        confirmLoading={importMutation.isPending}
      >
        <Form form={importForm} layout="vertical" onFinish={(values) => importMutation.mutate(values)}>
          <Form.Item name="accounts" label="科目 JSON" rules={[{ required: true }]}>
            <Input.TextArea
              rows={8}
              placeholder='[{"accountCode":"1004","accountName":"其他货币资金"}]'
            />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
