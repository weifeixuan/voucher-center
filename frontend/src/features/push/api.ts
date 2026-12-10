import { request } from '@/shared/api/client';
import type { PageResult } from '@/shared/api/types';
import type { PushTask, PushTaskQuery } from '@/features/push/types';

export function listPushTasks(query: PushTaskQuery): Promise<PageResult<PushTask>> {
  return request<PageResult<PushTask>>('/push-tasks', { query: { ...query } });
}

export function retryPushTask(id: number): Promise<void> {
  return request<void>(`/push-tasks/${id}/retry`, { method: 'POST' });
}
