import { Space, Typography } from 'antd';
import type { ReactNode } from 'react';

export default function PageHeader({
  title,
  extra,
}: {
  title: string;
  extra?: ReactNode;
}) {
  return (
    <Space
      style={{ width: '100%', justifyContent: 'space-between', marginBottom: 16 }}
      align="center"
    >
      <Typography.Title level={4} style={{ margin: 0 }}>
        {title}
      </Typography.Title>
      {extra}
    </Space>
  );
}
