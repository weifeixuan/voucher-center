import {
  Button,
  Checkbox,
  Divider,
  Drawer,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Tag,
  message,
} from 'antd';
import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import PageHeader from '@/shared/components/PageHeader';
import ErrorState from '@/shared/components/ErrorState';
import StatusTag from '@/shared/components/StatusTag';
import FilterBar from '@/shared/components/FilterBar';
import DataTable from '@/shared/components/DataTable';
import { actionsColumn, moneyColumn, textColumn } from '@/shared/components/columns';
import { useListState } from '@/shared/hooks/useListState';
import { formatAmount } from '@/shared/utils/format';
import { usePermission } from '@/shared/hooks/usePermission';
import { getEventMetadata } from '@/features/event/api';
import {
  createTemplate,
  disableTemplate,
  getBookMetadata,
  getTemplate,
  listAccounts,
  listTemplates,
  newTemplateVersion,
  publishTemplate,
  trialTemplate as runTemplateTrial,
  updateTemplate,
} from '@/features/config/api';
import type {
  SaveTemplateInput,
  SaveTemplateRuleInput,
  TemplateDetail,
  TemplateListItem,
  TemplateQuery,
  TrialEntry,
  TrialResult,
} from '@/features/config/types';

interface FilterValues {
  templateCode?: string;
  templateName?: string;
  bizModelCode?: string;
  eventTypeCode?: string;
  acctBookId?: number;
  status?: string;
}

interface TrialFormValues {
  bookId: number;
  bizDate: string;
  amounts: string;
  dimensions: string;
}

interface TrialDimension {
  code: string;
  valueCode: string;
  valueName?: string;
}

const defaultRules: SaveTemplateRuleInput[] = [
  {
    ruleCode: 'R1',
    lineNo: 1,
    side: 'DEBIT',
    subjectSourceType: 'FIXED',
    amountSourceType: 'ITEM',
    amountItemCode: 'PRINCIPAL',
    skipIfZero: true,
  },
  {
    ruleCode: 'R2',
    lineNo: 2,
    side: 'CREDIT',
    subjectSourceType: 'FIXED',
    amountSourceType: 'ITEM',
    amountItemCode: 'PRINCIPAL',
    skipIfZero: true,
  },
];

const sideOptions = [
  { value: 'DEBIT', label: '借' },
  { value: 'CREDIT', label: '贷' },
];
const subjectSourceOptions = [
  { value: 'FIXED', label: '固定科目' },
  { value: 'ROUTE', label: '科目路由' },
];
const amountSourceOptions = [
  { value: 'ITEM', label: '金额项' },
  { value: 'RATIO', label: '比例' },
  { value: 'BALANCE', label: '借贷平衡' },
  { value: 'FIXED', label: '固定金额' },
];

export default function TemplatesPage() {
  const list = useListState<FilterValues>();
  const [editorOpen, setEditorOpen] = useState(false);
  const [editing, setEditing] = useState<TemplateDetail | null>(null);
  const [trialTemplate, setTrialTemplate] = useState<TemplateListItem | null>(null);
  const [trialResult, setTrialResult] = useState<TrialResult | null>(null);
  const [form] = Form.useForm<SaveTemplateInput>();
  const [trialForm] = Form.useForm<TrialFormValues>();
  const queryClient = useQueryClient();
  const { hasPermission } = usePermission();
  const canManage = hasPermission('template:manage');
  const canPublish = hasPermission('template:publish');
  const bookId = Form.useWatch('acctBookId', form);
  const query: TemplateQuery = list.query;

  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['templates', query],
    queryFn: () => listTemplates(query),
  });
  const { data: eventMetadata } = useQuery({
    queryKey: ['event-options'],
    queryFn: getEventMetadata,
  });
  const { data: bookMetadata } = useQuery({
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
  const bizModelOptions = (eventMetadata?.bizModels ?? []).map((item) => ({
    value: item.code,
    label: item.desc,
  }));
  const eventTypeOptions = (eventMetadata?.eventTypes ?? []).map((item) => ({
    value: item.code,
    label: item.desc,
  }));
  const bookOptions = (bookMetadata?.books ?? []).map((book) => ({
    value: book.id,
    label: `${book.bookCode} · ${book.bookName}`,
  }));
  const accountOptions = (accounts?.items ?? []).map((account) => ({
    value: account.accountCode,
    label: `${account.accountCode} · ${account.accountName}`,
  }));
  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['templates'] });

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    form.setFieldsValue({
      voucherWord: '记',
      priority: 0,
      matchConditions: '[]',
      rules: defaultRules,
    });
    setEditorOpen(true);
  };

  const openEdit = async (row: TemplateListItem) => {
    const detail = await getTemplate(row.id);
    setEditing(detail);
    form.resetFields();
    form.setFieldsValue({
      ...detail,
      matchConditions: detail.matchConditions ?? '[]',
      acctBookId: detail.acctBookId ?? undefined,
      summaryTemplate: detail.summaryTemplate ?? undefined,
      rules: detail.rules.map((rule) => ({
        ...rule,
        accountCode: rule.accountCode ?? undefined,
        routeDimCode: rule.routeDimCode ?? undefined,
        amountItemCode: rule.amountItemCode ?? undefined,
        ratio: rule.ratio ?? undefined,
        fixedAmount: rule.fixedAmount ?? undefined,
        assistMapping: rule.assistMapping ?? undefined,
        summaryTemplate: rule.summaryTemplate ?? undefined,
      })),
    });
    setEditorOpen(true);
  };

  const save = useMutation({
    mutationFn: async (values: SaveTemplateInput) => {
      const payload = {
        ...values,
        rules: values.rules ?? [],
      };
      if (editing === null) {
        await createTemplate(payload);
      } else {
        await updateTemplate(editing.id, payload);
      }
    },
    onSuccess: async () => {
      message.success(editing === null ? '模板草稿已创建' : '模板草稿已保存');
      setEditorOpen(false);
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });

  const action = useMutation({
    mutationFn: async ({ id, name }: { id: number; name: 'publish' | 'disable' | 'version' }) => {
      if (name === 'publish') {
        await publishTemplate(id);
      } else if (name === 'disable') {
        await disableTemplate(id);
      } else {
        await newTemplateVersion(id);
      }
    },
    onSuccess: async () => {
      message.success('模板状态已更新');
      await invalidate();
    },
    onError: (caught) => message.error(caught.message),
  });

  const trial = useMutation({
    mutationFn: ({ id, values }: { id: number; values: TrialFormValues }) => {
      const amounts = JSON.parse(values.amounts) as Record<string, number>;
      const dimensions = JSON.parse(values.dimensions) as TrialDimension[];
      return runTemplateTrial(id, {
        bookId: values.bookId,
        bizDate: values.bizDate,
        amounts,
        dimensions,
      });
    },
    onSuccess: (result) => setTrialResult(result),
    onError: (caught) => message.error(caught.message),
  });

  const confirmAction = (row: TemplateListItem, name: 'publish' | 'disable' | 'version') => {
    const title = name === 'publish' ? '发布模板？' : name === 'disable' ? '停用模板？' : '创建新版本？';
    Modal.confirm({
      title,
      onOk: () => action.mutate({ id: row.id, name }),
    });
  };

  const openTrial = (row: TemplateListItem) => {
    setTrialTemplate(row);
    setTrialResult(null);
    trialForm.setFieldsValue({
      bookId: row.acctBookId ?? bookMetadata?.books[0]?.id,
      bizDate: new Date().toISOString().slice(0, 10),
      amounts: '{"PRINCIPAL":100000}',
      dimensions: '[{"code":"PRODUCT","valueCode":"P01","valueName":"个人消费贷"}]',
    });
  };

  return (
    <div>
      <PageHeader
        title="模板管理"
        extra={
          canManage ? (
            <Button type="primary" onClick={openCreate}>
              新建模板
            </Button>
          ) : undefined
        }
      />
      <FilterBar<FilterValues> onSearch={list.search} onReset={list.reset}>
        <Form.Item name="templateCode" label="模板编码">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="templateName" label="模板名称">
          <Input allowClear />
        </Form.Item>
        <Form.Item name="bizModelCode" label="业务模型">
          <Select allowClear style={{ width: 120 }} options={bizModelOptions} />
        </Form.Item>
        <Form.Item name="eventTypeCode" label="事件类型">
          <Select allowClear style={{ width: 130 }} options={eventTypeOptions} />
        </Form.Item>
        <Form.Item name="acctBookId" label="账套">
          <Select allowClear style={{ width: 180 }} options={bookOptions} />
        </Form.Item>
        <Form.Item name="status" label="状态">
          <Select
            allowClear
            style={{ width: 120 }}
            options={[
              { value: 'DRAFT', label: '草稿' },
              { value: 'PUBLISHED', label: '已发布' },
              { value: 'DISABLED', label: '已停用' },
            ]}
          />
        </Form.Item>
      </FilterBar>
      {error !== null ? (
        <ErrorState error={error} onRetry={() => refetch()} />
      ) : (
        <DataTable<TemplateListItem>
          rowKey="id"
          loading={isLoading}
          dataSource={data?.items ?? []}
          emptyText="没有符合条件的模板"
          columns={[
            textColumn<TemplateListItem>({
              title: '模板编码',
              dataIndex: 'templateCode',
              width: 180,
            }),
            textColumn<TemplateListItem>({
              title: '模板名称',
              dataIndex: 'templateName',
              width: 220,
              ellipsis: true,
            }),
            {
              title: '业务模型',
              width: 160,
              render: (_, row) => `${row.bizModelDesc}（${row.bizModelCode}）`,
            },
            {
              title: '事件类型',
              width: 180,
              render: (_, row) => `${row.eventTypeDesc}（${row.eventTypeCode}）`,
            },
            textColumn<TemplateListItem>({ title: '版本', dataIndex: 'version', width: 80 }),
            textColumn<TemplateListItem>({
              title: '凭证字',
              dataIndex: 'voucherWord',
              width: 90,
            }),
            textColumn<TemplateListItem>({
              title: '优先级',
              dataIndex: 'priority',
              width: 90,
            }),
            {
              title: '状态',
              width: 130,
              render: (_, row) => (
                <Space>
                  <StatusTag status={row.status} />
                  {row.status === 'DRAFT' && <Tag color="orange">可编辑</Tag>}
                </Space>
              ),
            },
            actionsColumn<TemplateListItem>({
              width: 300,
              render: (row) => (
                <Space wrap>
                  <Button size="small" onClick={() => void openEdit(row)}>
                    {row.status === 'DRAFT' ? '编辑' : '查看'}
                  </Button>
                  {row.status === 'DRAFT' && (
                    <Button size="small" disabled={!canPublish}
                            onClick={() => confirmAction(row, 'publish')}>
                      发布
                    </Button>
                  )}
                  {row.status === 'PUBLISHED' && (
                    <Button size="small" disabled={!canPublish}
                            onClick={() => confirmAction(row, 'disable')}>
                      停用
                    </Button>
                  )}
                  {row.status !== 'DRAFT' && (
                    <Button size="small" disabled={!canManage}
                            onClick={() => confirmAction(row, 'version')}>
                      新版本
                    </Button>
                  )}
                  <Button size="small" disabled={!canManage} onClick={() => openTrial(row)}>
                    试算
                  </Button>
                </Space>
              ),
            }),
          ]}
          pagination={list.pagination(data?.total ?? 0)}
        />
      )}

      <Drawer
        title={editing === null ? '新建模板' : `${editing.templateCode} v${editing.version}`}
        open={editorOpen}
        width={1100}
        onClose={() => setEditorOpen(false)}
        extra={
          editing?.status === 'DRAFT' || editing === null ? (
            <Space>
              <Button onClick={() => setEditorOpen(false)}>取消</Button>
              <Button type="primary" loading={save.isPending} onClick={() => form.submit()}>
                保存草稿
              </Button>
            </Space>
          ) : undefined
        }
      >
        <Form
          form={form}
          layout="vertical"
          disabled={editing !== null && editing.status !== 'DRAFT'}
          onFinish={(values) => save.mutate(values)}
        >
          <Space wrap align="start">
            <Form.Item name="templateCode" label="模板编码" rules={[{ required: true }]}>
              <Input disabled={editing !== null} style={{ width: 180 }} />
            </Form.Item>
            <Form.Item name="templateName" label="模板名称" rules={[{ required: true }]}>
              <Input style={{ width: 180 }} />
            </Form.Item>
            <Form.Item name="bizModelCode" label="业务模型" rules={[{ required: true }]}>
              <Select style={{ width: 130 }} options={bizModelOptions} />
            </Form.Item>
            <Form.Item name="eventTypeCode" label="事件类型" rules={[{ required: true }]}>
              <Select style={{ width: 140 }} options={eventTypeOptions} />
            </Form.Item>
            <Form.Item name="acctBookId" label="适用账套" rules={[{ required: true }]}>
              <Select style={{ width: 180 }} options={bookOptions} />
            </Form.Item>
            <Form.Item name="voucherWord" label="凭证字" rules={[{ required: true }]}>
              <Input style={{ width: 90 }} />
            </Form.Item>
            <Form.Item name="priority" label="优先级">
              <InputNumber style={{ width: 100 }} />
            </Form.Item>
            <Form.Item name="summaryTemplate" label="摘要模板">
              <Input style={{ width: 220 }} />
            </Form.Item>
          </Space>
          <Form.Item
            name="matchConditions"
            label="匹配条件 JSON"
            rules={[{ required: true }]}
            extra='示例：[{"code":"PRODUCT","values":["P01"]}]'
          >
            <Input.TextArea rows={3} />
          </Form.Item>
          <Divider>分录规则</Divider>
          <Form.List name="rules">
            {(fields, { add, remove }) => (
              <Space direction="vertical" style={{ width: '100%' }} size="middle">
                {fields.map((field) => (
                  <div key={field.key} style={{ border: '1px solid #eee', padding: 12 }}>
                    <Form.Item noStyle shouldUpdate>
                      {() => {
                        const subjectSource = form.getFieldValue([
                          'rules', field.name, 'subjectSourceType',
                        ]);
                        const amountSource = form.getFieldValue([
                          'rules', field.name, 'amountSourceType',
                        ]);
                        return (
                          <Space wrap align="start">
                            <Form.Item name={[field.name, 'ruleCode']} label="规则编码"
                                       rules={[{ required: true }]}>
                              <Input style={{ width: 100 }} />
                            </Form.Item>
                            <Form.Item name={[field.name, 'lineNo']} label="行序"
                                       rules={[{ required: true }]}>
                              <InputNumber min={1} style={{ width: 80 }} disabled />
                            </Form.Item>
                            <Form.Item name={[field.name, 'side']} label="方向"
                                       rules={[{ required: true }]}>
                              <Select style={{ width: 90 }} options={sideOptions} />
                            </Form.Item>
                            <Form.Item name={[field.name, 'subjectSourceType']} label="科目来源"
                                       rules={[{ required: true }]}>
                              <Select
                                style={{ width: 120 }}
                                options={subjectSourceOptions}
                                onChange={(value) => {
                                  form.setFieldValue(['rules', field.name, 'accountCode'], undefined);
                                  form.setFieldValue(['rules', field.name, 'routeDimCode'], undefined);
                                  if (value === 'ROUTE') {
                                    form.setFieldValue(['rules', field.name, 'accountCode'], undefined);
                                  }
                                }}
                              />
                            </Form.Item>
                            <Form.Item name={[field.name, 'accountCode']} label="固定科目">
                              <Select
                                allowClear
                                showSearch
                                optionFilterProp="label"
                                style={{ width: 200 }}
                                options={accountOptions}
                                disabled={subjectSource !== 'FIXED' || bookId === undefined}
                                placeholder={bookId === undefined ? '请先选择适用账套' : undefined}
                              />
                            </Form.Item>
                            <Form.Item name={[field.name, 'routeDimCode']} label="路由维度">
                              <Input placeholder="PRODUCT" style={{ width: 130 }}
                                     disabled={subjectSource !== 'ROUTE'} />
                            </Form.Item>
                            <Form.Item name={[field.name, 'amountSourceType']} label="金额来源"
                                       rules={[{ required: true }]}>
                              <Select
                                style={{ width: 120 }}
                                options={amountSourceOptions}
                                onChange={() => {
                                  form.setFieldValue(['rules', field.name, 'amountItemCode'], undefined);
                                  form.setFieldValue(['rules', field.name, 'ratio'], undefined);
                                  form.setFieldValue(['rules', field.name, 'fixedAmount'], undefined);
                                }}
                              />
                            </Form.Item>
                            <Form.Item name={[field.name, 'amountItemCode']} label="金额项">
                              <Input
                                placeholder="PRINCIPAL"
                                style={{ width: 130 }}
                                disabled={!['ITEM', 'RATIO'].includes(amountSource)}
                              />
                            </Form.Item>
                            <Form.Item name={[field.name, 'ratio']} label="比例">
                              <InputNumber style={{ width: 90 }}
                                           disabled={amountSource !== 'RATIO'} />
                            </Form.Item>
                            <Form.Item name={[field.name, 'fixedAmount']} label="固定金额">
                              <InputNumber style={{ width: 110 }}
                                           disabled={amountSource !== 'FIXED'} />
                            </Form.Item>
                            <Form.Item name={[field.name, 'summaryTemplate']} label="摘要">
                              <Input style={{ width: 160 }} />
                            </Form.Item>
                            <Form.Item name={[field.name, 'skipIfZero']} valuePropName="checked"
                                       label="零金额跳过">
                              <Checkbox />
                            </Form.Item>
                            <Button danger onClick={() => remove(field.name)}>删除</Button>
                          </Space>
                        );
                      }}
                    </Form.Item>
                  </div>
                ))}
                <Button
                  onClick={() => {
                    const currentRules = form.getFieldValue('rules') ?? [];
                    const nextLineNo = currentRules.reduce(
                      (max: number, rule: SaveTemplateRuleInput) => Math.max(max, rule.lineNo ?? 0),
                      0,
                    ) + 1;
                    add({
                      ruleCode: `R${nextLineNo}`,
                      lineNo: nextLineNo,
                      side: 'DEBIT',
                      subjectSourceType: 'FIXED',
                      amountSourceType: 'ITEM',
                      amountItemCode: 'PRINCIPAL',
                      skipIfZero: true,
                    });
                  }}
                  block
                >
                  新增规则
                </Button>
              </Space>
            )}
          </Form.List>
        </Form>
      </Drawer>

      <Modal
        title={`试算 · ${trialTemplate?.templateName ?? ''}`}
        open={trialTemplate !== null}
        width={900}
        footer={null}
        onCancel={() => setTrialTemplate(null)}
      >
        <Form
          form={trialForm}
          layout="inline"
          onFinish={(values) => {
            if (trialTemplate !== null) {
              trial.mutate({ id: trialTemplate.id, values });
            }
          }}
          style={{ marginBottom: 16, rowGap: 8 }}
        >
          <Form.Item name="bookId" label="账套" rules={[{ required: true }]}>
            <Select style={{ width: 180 }} options={bookOptions} />
          </Form.Item>
          <Form.Item name="bizDate" label="业务日期" rules={[{ required: true }]}>
            <Input type="date" />
          </Form.Item>
          <Form.Item name="amounts" label="金额项 JSON" rules={[{ required: true }]}>
            <Input style={{ width: 220 }} />
          </Form.Item>
          <Form.Item name="dimensions" label="维度 JSON" rules={[{ required: true }]}>
            <Input style={{ width: 260 }} />
          </Form.Item>
          <Button type="primary" htmlType="submit" loading={trial.isPending}>
            试算
          </Button>
        </Form>
        {trialResult !== null && (
          <>
            <Space style={{ marginBottom: 12 }}>
              <Tag color={trialResult.status === 'BALANCED' ? 'green' : 'red'}>
                {trialResult.status === 'BALANCED' ? '借贷平衡' : '试算失败'}
              </Tag>
              <span>借方：{formatAmount(trialResult.totalDebit)}</span>
              <span>贷方：{formatAmount(trialResult.totalCredit)}</span>
              {trialResult.reason !== null && <span>原因：{trialResult.reason}</span>}
            </Space>
            <DataTable<TrialEntry>
              rowKey="lineNo"
              size="small"
              pagination={false}
              dataSource={trialResult.entries}
              columns={[
                { title: '行', dataIndex: 'lineNo', width: 60 },
                {
                  title: '方向',
                  dataIndex: 'side',
                  width: 70,
                  render: (value: string) => (value === 'DEBIT' ? '借' : '贷'),
                },
                {
                  title: '科目',
                  width: 260,
                  render: (_, row) => `${row.accountCode} ${row.accountName}`,
                },
                moneyColumn<TrialEntry>({ title: '金额', width: 130, value: (row) => row.amount }),
                { title: '规则', dataIndex: 'ruleCode', width: 90 },
                { title: '摘要', dataIndex: 'summary', width: 220, ellipsis: true },
              ]}
            />
          </>
        )}
      </Modal>
    </div>
  );
}
