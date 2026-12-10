import { request } from '@/shared/api/client';
import type { PageResult } from '@/shared/api/types';
import type {
  CreateRoleInput,
  CreateTenantInput,
  CreateUserInput,
  Role,
  RoleQuery,
  Tenant,
  TenantQuery,
  User,
  UserQuery,
} from '@/features/system/types';

export function listTenants(query: TenantQuery): Promise<PageResult<Tenant>> {
  return request<PageResult<Tenant>>('/platform/tenants', { query: { ...query } });
}

export function createTenant(input: CreateTenantInput): Promise<{ tenantId: number }> {
  return request<{ tenantId: number }>('/platform/tenants', {
    method: 'POST',
    body: input,
  });
}

export function updateTenantStatus(id: number, status: string): Promise<void> {
  return request<void>(`/platform/tenants/${id}/status`, {
    method: 'PUT',
    body: { status },
  });
}

export function listUsers(query: UserQuery): Promise<PageResult<User>> {
  return request<PageResult<User>>('/users', { query: { ...query } });
}

export function createUser(input: CreateUserInput): Promise<{ userId: number }> {
  return request<{ userId: number }>('/users', { method: 'POST', body: input });
}

export function updateUserStatus(id: number, status: string): Promise<void> {
  return request<void>(`/users/${id}/status`, { method: 'PUT', body: { status } });
}

export function resetUserPassword(id: number, password: string): Promise<void> {
  return request<void>(`/users/${id}/reset-password`, {
    method: 'POST',
    body: { password },
  });
}

export function replaceUserRoles(id: number, roleIds: number[]): Promise<void> {
  return request<void>(`/users/${id}/roles`, { method: 'PUT', body: { roleIds } });
}

export function listRoles(query: RoleQuery): Promise<PageResult<Role>> {
  return request<PageResult<Role>>('/roles', { query: { ...query } });
}

export function createRole(input: CreateRoleInput): Promise<{ roleId: number }> {
  return request<{ roleId: number }>('/roles', { method: 'POST', body: input });
}

export function replaceRolePermissions(id: number, permissions: string[]): Promise<void> {
  return request<void>(`/roles/${id}/permissions`, {
    method: 'PUT',
    body: { permissions },
  });
}
