import { request } from '@/shared/api/client';
import type { LoginResult } from '@/features/auth/types';

export function login(username: string, password: string): Promise<LoginResult> {
  return request<LoginResult>('/auth/login', {
    method: 'POST',
    body: { username, password },
  });
}

export function changePassword(oldPassword: string, newPassword: string): Promise<void> {
  return request<void>('/auth/password', {
    method: 'POST',
    body: { oldPassword, newPassword },
  });
}
