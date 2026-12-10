import { Button, Form, Space } from 'antd';
import { useState, type ReactNode } from 'react';

interface FilterBarProps<TValues extends object> {
  children: ReactNode;
  onSearch: (values: TValues) => void;
  onReset: () => void;
}

/** 列表页统一筛选栏：内联表单 + 查询/重置按钮 */
export default function FilterBar<TValues extends object>({
  children,
  onSearch,
  onReset,
}: FilterBarProps<TValues>) {
  const [form] = Form.useForm<TValues>();
  const [formKey, setFormKey] = useState(0);

  const handleReset = () => {
    form.resetFields();
    setFormKey((key) => key + 1);
    onReset();
  };

  return (
    <Form<TValues>
      key={formKey}
      form={form}
      layout="inline"
      onFinish={onSearch}
      style={{ marginBottom: 16, rowGap: 8 }}
    >
      {children}
      <Form.Item>
        <Space>
          <Button type="primary" htmlType="submit">
            查询
          </Button>
          <Button onClick={handleReset}>重置</Button>
        </Space>
      </Form.Item>
    </Form>
  );
}
