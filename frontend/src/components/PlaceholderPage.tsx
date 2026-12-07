import { Empty, Typography } from 'antd';

/** 占位页。骨架阶段所有业务页面都显示它，等各模块实现时替换成真实页面 */
export default function PlaceholderPage({ title }: { title: string }) {
  return (
    <div>
      <Typography.Title level={4} style={{ marginTop: 0 }}>
        {title}
      </Typography.Title>
      <Empty description={`${title}：页面尚未实现`} />
    </div>
  );
}
