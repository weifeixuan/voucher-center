import { Alert, Button, Result } from 'antd';
import { ApiError } from '@/shared/api/client';

export default function ErrorState({
  error,
  onRetry,
}: {
  error: Error;
  onRetry?: () => void;
}) {
  if (error instanceof ApiError && error.code === 'FORBIDDEN') {
    return <Result status="403" title="403" subTitle="没有操作权限" />;
  }
  return (
    <Alert
      type="error"
      showIcon
      message={error.message || '请求失败'}
      action={
        onRetry === undefined ? undefined : (
          <Button size="small" onClick={onRetry}>
            重试
          </Button>
        )
      }
    />
  );
}
