import { Alert, Button, Card, Form, Input, Typography } from 'antd';
import { useState } from 'react';

interface LoginFormValues {
  username: string;
  password: string;
}

/** 登录页。登录只填用户名和密码，不填租户编码 */
export default function LoginPage() {
  const [submitted, setSubmitted] = useState(false);

  const handleFinish = () => {
    // 登录接口在后端的认证模块实现后接入，目前只展示页面结构
    setSubmitted(true);
  };

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        justifyContent: 'center',
        alignItems: 'center',
        background: '#f5f5f5',
      }}
    >
      <Card style={{ width: 400 }}>
        <Typography.Title level={4} style={{ textAlign: 'center', marginTop: 0 }}>
          业务凭证中台
        </Typography.Title>
        <Form<LoginFormValues> layout="vertical" onFinish={handleFinish}>
          <Form.Item
            label="用户名"
            name="username"
            rules={[{ required: true, message: '请输入用户名' }]}
          >
            <Input autoComplete="username" />
          </Form.Item>
          <Form.Item
            label="密码"
            name="password"
            rules={[{ required: true, message: '请输入密码' }]}
          >
            <Input.Password autoComplete="current-password" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block>
            登录
          </Button>
        </Form>
        {submitted && (
          <Alert
            style={{ marginTop: 16 }}
            type="info"
            showIcon
            message="登录功能尚未实现"
            description="当前是项目骨架，登录接口将在认证模块中实现。"
          />
        )}
      </Card>
    </div>
  );
}
