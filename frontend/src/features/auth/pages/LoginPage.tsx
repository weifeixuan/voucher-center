import { Alert, Button, Card, Form, Input, Typography } from 'antd';
import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { login } from '@/features/auth/api';
import { useAuth } from '@/shared/auth/auth';

interface LoginFormValues {
  username: string;
  password: string;
}

/** 登录页。登录只填用户名和密码，不填租户编码 */
export default function LoginPage() {
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();
  const { signIn } = useAuth();

  const handleFinish = async (values: LoginFormValues) => {
    setSubmitting(true);
    setError(null);
    try {
      const result = await login(values.username, values.password);
      signIn({
        token: result.accessToken,
        userType: result.userType,
        realName: result.realName,
        mustChangePassword: result.mustChangePassword,
        permissions: result.permissions,
        tenantId: result.tenantId,
      });
      if (result.mustChangePassword) {
        navigate('/change-password', { replace: true });
        return;
      }
      const from = (location.state as { from?: string } | null)?.from;
      navigate(from ?? (result.userType === 'PLATFORM' ? '/tenants' : '/events'), {
        replace: true,
      });
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : '登录失败');
    } finally {
      setSubmitting(false);
    }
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
          <Button type="primary" htmlType="submit" block loading={submitting}>
            登录
          </Button>
        </Form>
        {error !== null && (
          <Alert
            style={{ marginTop: 16 }}
            type="error"
            showIcon
            message="登录失败"
            description={error}
          />
        )}
      </Card>
    </div>
  );
}
