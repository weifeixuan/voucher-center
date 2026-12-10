import { Tag } from 'antd';

const LABELS: Record<string, { text: string; color: string }> = {
  RECEIVED: { text: '已接收', color: 'blue' },
  GENERATED: { text: '已生成', color: 'green' },
  NOT_MATCHED: { text: '未匹配', color: 'orange' },
  FAILED: { text: '失败', color: 'red' },
  REVERSED: { text: '已冲销', color: 'red' },
  PENDING: { text: '待推送', color: 'blue' },
  PUSHING: { text: '推送中', color: 'processing' },
  SUCCESS: { text: '成功', color: 'green' },
  CANCELED: { text: '已取消', color: 'default' },
  VOIDED: { text: '已作废', color: 'default' },
};

export default function StatusTag({ status }: { status: string | null | undefined }) {
  if (status === null || status === undefined || status === '') {
    return <Tag>-</Tag>;
  }
  const label = LABELS[status];
  return <Tag color={label?.color}>{label?.text ?? status}</Tag>;
}
