export interface Tenant {
  id: number;
  tenantCode: string;
  tenantName: string;
  status: string;
  createTime: string;
}

export interface UserRoleRef {
  id: number;
  roleCode: string;
  roleName: string;
}

export interface User {
  id: number;
  username: string;
  realName: string;
  status: string;
  mustChangePassword: boolean;
  roles: UserRoleRef[];
}

export interface Role {
  id: number;
  roleCode: string;
  roleName: string;
  builtIn: boolean;
  permissions: string[];
}

export interface TenantQuery {
  tenantCode?: string;
  tenantName?: string;
  status?: string;
  page: number;
  size: number;
}

export interface UserQuery {
  username?: string;
  realName?: string;
  status?: string;
  page: number;
  size: number;
}

export interface RoleQuery {
  roleCode?: string;
  roleName?: string;
  page: number;
  size: number;
}

export interface CreateTenantInput {
  tenantCode: string;
  tenantName: string;
  adminUsername: string;
  adminPassword: string;
  adminRealName: string;
}

export interface CreateUserInput {
  username: string;
  realName: string;
  password: string;
  roleIds: number[];
}

export interface CreateRoleInput {
  roleCode: string;
  roleName: string;
  remark?: string;
}
