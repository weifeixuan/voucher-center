import { Button, Descriptions, Space, Spin, Table, Typography } from 'antd';
import { useQuery } from '@tanstack/react-query';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { getVoucher } from '@/features/voucher/api';
import PageHeader from '@/shared/components/PageHeader';
import ErrorState from '@/shared/components/ErrorState';
import StatusTag from '@/shared/components/StatusTag';
import { formatAmount, formatDateTime } from '@/shared/utils/format';
import { usePermission } from '@/shared/hooks/usePermission';

export default function VoucherDetailPage() {
  const { id } = useParams();
  const voucherId = Number(id);
  const navigate = useNavigate();
  const location = useLocation();
  const returnTo = (location.state as { from?: string } | null)?.from ?? '/vouchers';
  const { hasPermission } = usePermission();
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['voucher', voucherId],
    queryFn: () => getVoucher(voucherId),
    enabled: Number.isFinite(voucherId),
  });

  return (
    <div>
      <PageHeader
        title="凭证详情"
        extra={
          <Space>
            {hasPermission('push:view') && (
              <Button
                onClick={() =>
                  navigate(`/push-tasks?voucherNo=${encodeURIComponent(data?.voucherNo ?? '')}`)
                }
                disabled={data === undefined}
              >
                查看推送任务
              </Button>
            )}
            <Button onClick={() => navigate(returnTo)}>
              {returnTo.startsWith('/push-tasks') ? '返回推送监控' : '返回列表'}
            </Button>
          </Space>
        }
      />
      {error !== null && <ErrorState error={error} onRetry={() => refetch()} />}
      {isLoading ? (
        <Spin />
      ) : data === undefined ? null : (
        <Space direction="vertical" size="large" style={{ width: '100%' }}>
          <Descriptions bordered column={3} size="small">
            <Descriptions.Item label="凭证号">{data.voucherNo}</Descriptions.Item>
            <Descriptions.Item label="账套">{data.bookCode}</Descriptions.Item>
            <Descriptions.Item label="凭证字">{data.voucherWord}</Descriptions.Item>
            <Descriptions.Item label="记账日期">{data.postingDate}</Descriptions.Item>
            <Descriptions.Item label="凭证状态">
              <StatusTag status={data.status} />
            </Descriptions.Item>
            <Descriptions.Item label="推送状态">
              <StatusTag status={data.pushStatus} />
            </Descriptions.Item>
            <Descriptions.Item label="借方合计">
              {formatAmount(data.totalDebit)}
            </Descriptions.Item>
            <Descriptions.Item label="贷方合计">
              {formatAmount(data.totalCredit)}
            </Descriptions.Item>
            <Descriptions.Item label="来源事件">{data.eventId}</Descriptions.Item>
            <Descriptions.Item label="模板">{data.templateId}</Descriptions.Item>
            <Descriptions.Item label="来源类型">{data.sourceType}</Descriptions.Item>
            <Descriptions.Item label="外部凭证号">
              {data.extVoucherNo ?? '-'}
            </Descriptions.Item>
            <Descriptions.Item label="推送尝试次数">
              {data.pushAttemptCount ?? '-'}
            </Descriptions.Item>
            <Descriptions.Item label="推送成功时间">
              {formatDateTime(data.pushTime)}
            </Descriptions.Item>
            <Descriptions.Item label="推送失败原因" span={3}>
              {data.pushErrorMsg ?? '-'}
            </Descriptions.Item>
          </Descriptions>
          <div>
            <Typography.Title level={5}>分录</Typography.Title>
            <Table
              size="small"
              rowKey="lineNo"
              pagination={false}
              scroll={{ x: 'max-content' }}
              dataSource={data.entries}
              columns={[
                { title: '行号', dataIndex: 'lineNo', width: 70 },
                { title: '摘要', dataIndex: 'summary' },
                { title: '科目编码', dataIndex: 'accountCode' },
                { title: '科目名称', dataIndex: 'accountName' },
                {
                  title: '方向',
                  dataIndex: 'side',
                  render: (value: string) => (value === 'DEBIT' ? '借' : '贷'),
                },
                {
                  title: '金额',
                  dataIndex: 'amount',
                  align: 'right',
                  render: (value: number) => formatAmount(value),
                },
                {
                  title: '辅助核算',
                  dataIndex: 'assists',
                  render: (assists: { type: string; code: string; name: string }[]) =>
                    assists.map((item) => `${item.type}:${item.name}`).join('，') || '-',
                },
                { title: '规则编码', dataIndex: 'ruleCode', render: (value) => value ?? '-' },
              ]}
            />
          </div>
        </Space>
      )}
    </div>
  );
}
