import { Alert, Button, Card, Form, Input, Typography } from 'antd';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { changePassword } from '@/features/auth/api';
import { useAuth } from '@/shared/auth/auth';

interface ChangePasswordValues {
  oldPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export default function ChangePasswordPage() {
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const { auth, updateAuth } = useAuth();
  const navigate = useNavigate();

  const handleFinish = async (values: ChangePasswordValues) => {
    setSubmitting(true);
    setError(null);
    try {
      await changePassword(values.oldPassword, values.newPassword);
      if (auth === null) {
        navigate('/login', { replace: true });
        return;
      }
      updateAuth({ ...auth, mustChangePassword: false });
      navigate(auth.userType === 'PLATFORM' ? '/tenants' : '/events', { replace: true });
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : '修改密码失败');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center' }}>
      <Card style={{ width: 420 }}>
        <Typography.Title level={4} style={{ marginTop: 0 }}>
          首次登录修改密码
        </Typography.Title>
        <Form<ChangePasswordValues> layout="vertical" onFinish={handleFinish}>
          <Form.Item label="原密码" name="oldPassword" rules={[{ required: true }]}>
            <Input.Password autoComplete="current-password" />
          </Form.Item>
          <Form.Item
            label="新密码"
            name="newPassword"
            rules={[{ required: true }, { min: 8, message: '至少 8 位' }]}
          >
            <Input.Password autoComplete="new-password" />
          </Form.Item>
          <Form.Item
            label="确认新密码"
            name="confirmPassword"
            dependencies={['newPassword']}
            rules={[
              { required: true },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  return value === getFieldValue('newPassword')
                    ? Promise.resolve()
                    : Promise.reject(new Error('两次输入的密码不一致'));
                },
              }),
            ]}
          >
            <Input.Password autoComplete="new-password" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={submitting}>
            保存
          </Button>
        </Form>
        {error !== null && (
          <Alert style={{ marginTop: 16 }} type="error" showIcon message={error} />
        )}
      </Card>
    </div>
  );
}
