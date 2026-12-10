import { Button, Collapse, Descriptions, Space, Spin, Table, Typography } from 'antd';
import { useQuery } from '@tanstack/react-query';
import { useNavigate, useParams } from 'react-router-dom';
import { getEvent } from '@/features/event/api';
import PageHeader from '@/shared/components/PageHeader';
import ErrorState from '@/shared/components/ErrorState';
import StatusTag from '@/shared/components/StatusTag';
import { usePermission } from '@/shared/hooks/usePermission';
import { formatAmount } from '@/shared/utils/format';

export default function EventDetailPage() {
  const { id } = useParams();
  const eventId = Number(id);
  const navigate = useNavigate();
  const { hasPermission } = usePermission();
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: ['event', eventId],
    queryFn: () => getEvent(eventId),
    enabled: Number.isFinite(eventId),
  });

  return (
    <div>
      <PageHeader
        title="事件详情"
        extra={<Button onClick={() => navigate('/events')}>返回列表</Button>}
      />
      {error !== null && <ErrorState error={error} onRetry={() => refetch()} />}
      {isLoading ? (
        <Spin />
      ) : data === undefined ? null : (
        <Space direction="vertical" size="large" style={{ width: '100%' }}>
          <Descriptions bordered column={3} size="small">
            <Descriptions.Item label="来源事件号">{data.sourceEventNo}</Descriptions.Item>
            <Descriptions.Item label="来源系统">{data.sourceSystem}</Descriptions.Item>
            <Descriptions.Item label="状态">
              <StatusTag status={data.status} />
            </Descriptions.Item>
            <Descriptions.Item label="业务模型">
              {data.bizModelDesc}（{data.bizModel}）
            </Descriptions.Item>
            <Descriptions.Item label="事件类型">
              {data.eventTypeDesc}（{data.eventType}）
            </Descriptions.Item>
            <Descriptions.Item label="账套">{data.bookCode}</Descriptions.Item>
            <Descriptions.Item label="业务日期">{data.bizDate}</Descriptions.Item>
            <Descriptions.Item label="单据类型">{data.docType ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="单据号">{data.docNo ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="凭证号">
              {data.voucherNo ? (
                <Space>
                  <span>{data.voucherNo}</span>
                  {hasPermission('voucher:view') && (
                    <Button
                      size="small"
                      onClick={() =>
                        navigate(
                          `/vouchers?voucherNo=${encodeURIComponent(data.voucherNo ?? '')}`,
                        )
                      }
                    >
                      查看凭证
                    </Button>
                  )}
                </Space>
              ) : '-'}
            </Descriptions.Item>
            <Descriptions.Item label="匹配模板">
              {data.matchedTemplateId ?? '-'}
            </Descriptions.Item>
            <Descriptions.Item label="失败原因">{data.errorMsg ?? '-'}</Descriptions.Item>
          </Descriptions>
          <div>
            <Typography.Title level={5}>金额项</Typography.Title>
            <Table
              size="small"
              rowKey="item"
              pagination={false}
              scroll={{ x: 'max-content' }}
              dataSource={data.amounts}
              columns={[
                { title: '金额项', dataIndex: 'item' },
                {
                  title: '金额',
                  dataIndex: 'amount',
                  align: 'right',
                  render: (value: number) => formatAmount(value),
                },
              ]}
            />
          </div>
          <div>
            <Typography.Title level={5}>维度</Typography.Title>
            <Table
              size="small"
              rowKey={(row) => `${row.code}:${row.valueCode}`}
              pagination={false}
              scroll={{ x: 'max-content' }}
              dataSource={data.dimensions}
              columns={[
                { title: '维度', dataIndex: 'code' },
                { title: '值编码', dataIndex: 'valueCode' },
                { title: '值名称', dataIndex: 'valueName' },
              ]}
            />
          </div>
          <div>
            <Typography.Title level={5}>原始报文</Typography.Title>
            <Collapse
              items={[
                {
                  key: 'raw',
                  label: '展开查看原始报文',
                  children: (
                    <Typography.Paragraph code style={{ whiteSpace: 'pre-wrap' }}>
                      {data.rawPayload}
                    </Typography.Paragraph>
                  ),
                },
              ]}
            />
          </div>
        </Space>
      )}
    </div>
  );
}
